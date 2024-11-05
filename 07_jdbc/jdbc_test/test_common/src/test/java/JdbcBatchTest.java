/*
 * Copyright (c) Huawei Technologies Co., Ltd. 2012-2021. All rights reserved.
 */

import org.opengauss.driver.DriverInfoManager;
import org.opengauss.driver.IDriverInfo;
import org.opengauss.vo.BatchInsertVo;
import common.testcase.BaseJdbcTestCase;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

/**
 * description:this for JdbcBatchTest Class
 * Copyright (c) Huawei Technologies Co., Ltd. 2012-2021.
 *
 * @author Administrator
 * @version [openGauss_debug 0.0.1 2021/3/15]
 * @since 2021/3/15
 */
public class JdbcBatchTest extends BaseJdbcTestCase {
    private static final String tableName = "t_batch_insert";
    IDriverInfo info = DriverInfoManager.getInfo();
    Connection conn = null;
    @Before
    public void setUp() throws SQLException {
        conn = DriverInfoManager.getConnection(info);
        dropTable();
        createTable();
        initAutoId();
    }

    @After
    public void teardown() throws SQLException {
        dropTable();
        conn.close();
        conn = null;
    }

    @Test
    public void testInsert() throws SQLException {
        int insertNum = 10;
        for (int i = 0; i < insertNum; i++) {
            BatchInsertVo vo = new BatchInsertVo();
            vo.id = getNextId();
            vo.data = "this is test " + vo.id;
            executeSql(insertFormat(vo.toInsertData()));
        }
        assertEquals(insertNum, count());
    }
    
    @Test
    public void testBatchModeOff() throws SQLException {
        String sql = insertFormat(BatchInsertVo.toPrepareStmt());
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < 4; i++) {
                ps.setInt(1, i);
                ps.setString(2, "aaa");
                ps.addBatch();
            }
            int[] rets = ps.executeBatch();
            assertEquals(4, rets.length);
            assertArrayEquals(new int[]{1, 1, 1, 1}, rets);
        }
    }
    

    @Test
    public void testOneBatchInsert() throws SQLException {
        int insertNum = 1000;
        testBatchInsert(insertNum);
        assertEquals(insertNum, count());
    }

    @Test
    public void testManyBatchInsert() throws SQLException {
        int n = 10;
        int insertNum = 1000;
        AtomicInteger taskNumber = new AtomicInteger(n);
        for (int i = 0; i < n ; i++) {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        testBatchInsert(insertNum);
                    } catch (SQLException throwables) {
                         System.out.println("insert with error!");
                    } finally {
                        taskNumber.getAndDecrement();
                    }
                }
            }).start();
        }
        // in ms
        long perWait = 200;
        // wait 3 min
        long waitTime = (3 * 60 * 1000) / perWait;
        while (taskNumber.get() != 0 && waitTime > 0) {
            try {
                Thread.sleep(perWait);
                waitTime -= 1;
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        assertEquals(n * insertNum, count());
    }

    public void testBatchInsert(int insertNum) throws SQLException {
        try (Connection conn = DriverInfoManager.getConnection(info)) {
            try (PreparedStatement ps = conn.prepareStatement(insertFormat(BatchInsertVo.toPrepareStmt()))) {
                for (int i = 0; i < insertNum; i++) {
                    int id = getNextId();
                    ps.setInt(1, id);
                    ps.setString(2, "this is test = " + id);
                    ps.addBatch();
                }
                ps.executeBatch();
                ps.clearBatch();
            }
        }
    }

    private String insertFormat(String insertData) {
        return String.format(Locale.ENGLISH, "insert into %s values %s",
                getTableName(),
                insertData);
    }

    @Override
    public Connection getConn() {
        return conn;
    }

    @Override
    public String getTableName() {
        return tableName;
    }

    @Override
    public String getTableColumns4Create() {
        return BatchInsertVo.createColumns();
    }

    public static class BatchInsertVoParse implements ParseResultSet<BatchInsertVo> {
        @Override
        public BatchInsertVo parse(ResultSet rs) throws SQLException {
            BatchInsertVo vo = new BatchInsertVo();
            vo.id = rs.getInt(1);
            vo.data = rs.getString(2);
            return vo;
        }
    }
}
