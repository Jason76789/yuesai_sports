#!/usr/bin/env python3
"""跃赛项目 -> GitHub 增量同步（智能版）。

核心优化：本地文件用 git hash-object 算 blob SHA，与远端 tree 对比，
SHA 相同直接复用（不上传），只对变动/新增文件建 blob。
调用次数从「全量文件数」降到「变动文件数」，避免高频调用被限流/拦截。

流程：GET ref -> GET commit -> GET tree(recursive) -> 对比复用 ->
      仅变动文件 POST blobs -> POST tree -> POST commit -> PATCH ref。
删除的文件（本地已不存在）自动从 tree 中剔除。
"""
import base64
import json
import os
import subprocess
import sys
import time
import urllib.request
import urllib.error

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OWNER, REPO, BRANCH = "Jason76789", "yuesai_sports", "main"
API = f"https://api.github.com/repos/{OWNER}/{REPO}"
MESSAGE = sys.argv[1] if len(sys.argv) > 1 else "chore: 同步项目代码"


def token():
    tok = os.environ.get("GH_TOKEN", "").strip()
    if tok:
        return tok
    p = subprocess.run(["git", "credential", "fill"], input=b"protocol=https\nhost=github.com\n\n",
                       capture_output=True, cwd=ROOT)
    for line in p.stdout.decode("utf-8", "replace").splitlines():
        if line.startswith("password="):
            return line.split("=", 1)[1].strip()
    raise RuntimeError("无 GitHub 令牌")


H = {"Authorization": f"Bearer {token()}", "User-Agent": "yuesai-sync",
     "Accept": "application/vnd.github+json", "X-GitHub-Api-Version": "2022-11-28"}


def api(method, path, body=None, retries=4):
    data = json.dumps(body).encode("utf-8") if body is not None else None
    req = urllib.request.Request(f"{API}{path}", data=data, headers=H, method=method)
    for attempt in range(retries):
        try:
            with urllib.request.urlopen(req, timeout=60) as r:
                return json.loads(r.read().decode("utf-8"))
        except urllib.error.HTTPError as e:
            detail = e.read().decode("utf-8", "replace")
            if e.code < 500:
                raise RuntimeError(f"{method} {path} HTTP {e.code}: {detail}") from e
            last = e
        except Exception as e:
            last = e
        if attempt < retries - 1:
            time.sleep(2 * (attempt + 1))
    raise RuntimeError(f"{method} {path} 失败: {last}")


def local_sha(path):
    """用 git hash-object 算文件 blob SHA（与 GitHub blob SHA 算法一致）。"""
    full = os.path.join(ROOT, path)
    p = subprocess.run(["git", "hash-object", full], capture_output=True, cwd=ROOT)
    return p.stdout.decode("ascii").strip()


def main():
    print(f"提交说明: {MESSAGE}", flush=True)

    # 远端当前状态
    ref = api("GET", f"/git/ref/heads/{BRANCH}")
    base_commit = ref["object"]["sha"]
    commit = api("GET", f"/git/commits/{base_commit}")
    base_tree = commit["tree"]["sha"]
    rtree = api("GET", f"/git/trees/{base_tree}?recursive=1")
    remote = {e["path"]: e["sha"] for e in rtree["tree"] if e["type"] == "blob"}
    print(f"远端基线 commit={base_commit[:12]}, blob 数={len(remote)}", flush=True)

    # 本地文件清单
    out = subprocess.run(["git", "-c", "core.quotepath=false", "ls-files"], capture_output=True, cwd=ROOT)
    files = [ln for ln in out.stdout.decode("utf-8").splitlines() if ln.strip()]
    local = {}
    for rel in files:
        full = os.path.join(ROOT, rel)
        if os.path.isfile(full):
            local[rel.lstrip("\ufeff")] = local_sha(rel)

    # 对比：复用远端 SHA，仅变动文件上传
    tree = []
    changed = []
    for rel, sha in local.items():
        if remote.get(rel) == sha:
            tree.append({"path": rel, "mode": "100644", "type": "blob", "sha": sha})
        else:
            changed.append((rel, sha))

    # 删除的：远端有、本地无
    removed = [p for p in remote if p not in local]
    print(f"新增/变动 {len(changed)} 个，删除 {len(removed)} 个，复用 {len(tree)} 个", flush=True)

    for i, (rel, sha) in enumerate(changed, 1):
        full = os.path.join(ROOT, rel)
        with open(full, "rb") as f:
            b64 = base64.b64encode(f.read()).decode("ascii")
        blob = api("POST", "/git/blobs", {"content": b64, "encoding": "base64"})
        if blob["sha"] != sha:
            print(f"  警告: {rel} SHA 不一致 {blob['sha'][:8]} vs {sha[:8]}", flush=True)
        tree.append({"path": rel, "mode": "100644", "type": "blob", "sha": blob["sha"]})
        print(f"  上传 {i}/{len(changed)}: {rel}", flush=True)

    print("创建 tree...", flush=True)
    nt = api("POST", "/git/trees", {"tree": tree})
    print("创建 commit...", flush=True)
    nc = api("POST", "/git/commits", {"message": MESSAGE, "tree": nt["sha"], "parents": [base_commit]})
    api("PATCH", f"/git/refs/heads/{BRANCH}", {"sha": nc["sha"], "force": True})
    sha = nc["sha"]
    print(f"完成: https://github.com/{OWNER}/{REPO}/commit/{sha[:12]}", flush=True)
    print(f"FULL_SHA={sha}", flush=True)


if __name__ == "__main__":
    main()
