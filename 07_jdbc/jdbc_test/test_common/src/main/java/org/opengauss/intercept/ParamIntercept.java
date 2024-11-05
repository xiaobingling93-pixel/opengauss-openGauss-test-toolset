/*
 * Copyright (c) Huawei Technologies Co.,Ltd. 2023. All rights reserved.
 */
package org.opengauss.intercept;

import org.apache.ibatis.executor.parameter.ParameterHandler;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Plugin;
import org.apache.ibatis.plugin.Signature;

import java.sql.PreparedStatement;

/**
 * Title: the StatementIntercept class.
 * <p>
 * Description:
 *
 * @author justbk
 * @version [Tools 0.0.1, 2023/7/24]
 * @since 2023/7/24
 */
@Intercepts(value = {
        @Signature(type= ParameterHandler.class, method = "getParameterObject", args = {}),
        @Signature(type= ParameterHandler.class, method = "setParameters", args = {PreparedStatement.class})
})
public class ParamIntercept implements Interceptor {
    @Override
    public Object intercept(final Invocation invocation) throws Throwable {
        return DataRecordFactory.getParamRecord().doRecord(invocation);
    }
    
    @Override
    public Object plugin(final Object target) {
        return Plugin.wrap(target, this);
    }
}
