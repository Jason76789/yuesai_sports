package com.example.project.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.project.common.constants.Constants;
import com.example.project.entity.OperationLog;
import com.example.project.entity.SysUser;
import com.example.project.mapper.OperationLogMapper;
import com.example.project.mapper.SysUserMapper;
import com.example.project.service.OperationLogService;
import com.example.project.vo.OperationLogVO;
import com.example.project.vo.PageVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 操作日志服务实现：按届查询，可按业务类型与动作筛选，操作人姓名批量补齐。
 */
@Slf4j
@Service
public class OperationLogServiceImpl implements OperationLogService {

    private final OperationLogMapper operationLogMapper;

    private final SysUserMapper sysUserMapper;

    public OperationLogServiceImpl(OperationLogMapper operationLogMapper,
                                   SysUserMapper sysUserMapper) {
        this.operationLogMapper = operationLogMapper;
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    public PageVO<OperationLogVO> listByMeet(Long meetId, String businessType, String action,
                                             int page, int size) {
        Page<OperationLog> pageParam = new Page<>(Math.max(page, 1), normalizeSize(size));
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<OperationLog>()
                .eq(OperationLog::getMeetId, meetId)
                .eq(businessType != null && !businessType.isBlank(),
                        OperationLog::getBusinessType, businessType)
                .eq(action != null && !action.isBlank(), OperationLog::getAction, action)
                .orderByDesc(OperationLog::getId);
        Page<OperationLog> result = operationLogMapper.selectPage(pageParam, wrapper);

        // 批量补操作人姓名
        Set<Long> operatorIds = result.getRecords().stream()
                .map(OperationLog::getOperatorId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> names = operatorIds.isEmpty() ? Map.of()
                : sysUserMapper.selectBatchIds(operatorIds).stream()
                        .collect(Collectors.toMap(SysUser::getId, SysUser::getRealName));
        List<OperationLogVO> records = result.getRecords().stream()
                .map(log1 -> {
                    OperationLogVO vo = new OperationLogVO();
                    vo.setId(log1.getId());
                    vo.setMeetId(log1.getMeetId());
                    vo.setBusinessType(log1.getBusinessType());
                    vo.setBusinessId(log1.getBusinessId());
                    vo.setAction(log1.getAction());
                    vo.setOperatorName(names.get(log1.getOperatorId()));
                    vo.setReason(log1.getReason());
                    vo.setBeforeData(log1.getBeforeData());
                    vo.setAfterData(log1.getAfterData());
                    vo.setCreateTime(log1.getCreateTime());
                    return vo;
                }).collect(Collectors.toList());
        return new PageVO<>(records, result.getTotal());
    }

    private int normalizeSize(int size) {
        if (size <= 0) {
            return Constants.DEFAULT_PAGE_SIZE;
        }
        return Math.min(size, Constants.MAX_PAGE_SIZE);
    }
}
