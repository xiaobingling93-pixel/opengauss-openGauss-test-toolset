/*
 * Copyright (c) Huawei Technologies Co.,Ltd. 2023. All rights reserved.
 */
package org.opengauss.driver.conn;

import java.sql.Connection;

/**
 * Title: the ConnectionProvider interface.
 * <p>
 * Description:
 *
 * @author justbk
 * @version [Tools 0.0.1, 2023/8/8]
 * @since 2023/8/8
 */
public interface ConnectionProvider {
    public Connection getConn();
    public Connection getNewConnection();
}
