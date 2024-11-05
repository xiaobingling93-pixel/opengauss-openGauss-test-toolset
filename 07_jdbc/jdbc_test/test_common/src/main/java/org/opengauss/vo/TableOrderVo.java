/*
 * Copyright (c) Huawei Technologies Co., Ltd. 2012-2021. All rights reserved.
 */

package org.opengauss.vo;

/**
 * description:this for TableOrderVo Class
 * Copyright (c) Huawei Technologies Co., Ltd. 2012-2021.
 *
 * @author Administrator
 * @version [openGauss_debug 0.0.1 2021/5/8]
 * @since 2021/5/8
 */
public class TableOrderVo {
    public Integer orderId;
    public Integer userId;
    public String data;
    public static String createColumns() {
        StringBuilder sb = new StringBuilder(128);
        sb.append("(");
        sb.append("order_id int,");
        sb.append("\n");
        sb.append("user_id int,");
        sb.append("\n");
        sb.append("data VARCHAR(100)");
//        sb.append("\n");
//        sb.append(" PRIMARY KEY (order_id)");
        sb.append(")");
        return sb.toString();
    }

    public static TableOrderVo deleteAllVo() {
        TableOrderVo vo = new TableOrderVo();
        vo.orderId = -1000;
        vo.userId = -1000;
        vo.data = null;
        return vo;
    }

    @Override
    protected Object clone() throws CloneNotSupportedException {
        TableOrderVo vo = new TableOrderVo();
        vo.data = this.data;
        vo.orderId = this.orderId;
        vo.userId = this.userId;
        return vo;
    }

    @Override
    public String toString() {
        return "TableOrderVo{" +
                "orderId=" + orderId +
                ", userId=" + userId +
                ", data='" + data + '\'' +
                '}';
    }
}
