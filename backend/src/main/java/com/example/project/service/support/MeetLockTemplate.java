package com.example.project.service.support;

import com.example.project.common.BusinessException;
import com.example.project.common.ResultCode;
import com.example.project.entity.SportsMeet;
import com.example.project.mapper.SportsMeetMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Function;

/**
 * 赛事行锁模板：所有改报名/赛程/成绩状态的事务统一入口。
 * 事务内先 SELECT ... FOR UPDATE 锁赛事行（统一锁顺序），隔离级别 READ COMMITTED。
 */
@Slf4j
@Component
public class MeetLockTemplate {

    private final SportsMeetMapper sportsMeetMapper;

    private final TransactionTemplate readCommittedTemplate;

    public MeetLockTemplate(SportsMeetMapper sportsMeetMapper, PlatformTransactionManager transactionManager) {
        this.sportsMeetMapper = sportsMeetMapper;
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        this.readCommittedTemplate = template;
    }

    /**
     * 在「锁赛事行 + READ COMMITTED 事务」内执行动作。
     *
     * @param meetId 赛事 ID
     * @param action 以锁定的赛事行（状态/截止时间/上限/积分方案）为入参的业务闭包
     * @return 闭包返回值
     */
    public <T> T executeWithMeetLock(Long meetId, Function<SportsMeet, T> action) {
        T result = readCommittedTemplate.execute(status -> {
            SportsMeet meet = sportsMeetMapper.selectForUpdate(meetId);
            if (meet == null) {
                throw new BusinessException(ResultCode.NOT_FOUND, "赛事不存在");
            }
            return action.apply(meet);
        });
        if (result == null && Boolean.FALSE.equals(readCommittedTemplate.isReadOnly())) {
            // 事务正常返回 null 属合法场景（如 void 语义），此处不做处理
            log.debug("赛事锁事务返回 null: meetId={}", meetId);
        }
        return result;
    }
}
