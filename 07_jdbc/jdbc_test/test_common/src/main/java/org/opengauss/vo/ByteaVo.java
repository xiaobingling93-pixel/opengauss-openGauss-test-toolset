/*
 * Copyright (c) Huawei Technologies Co., Ltd. 2012-2021. All rights reserved.
 */

package org.opengauss.vo;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.io.OutputStream;
import java.sql.Blob;
import java.sql.SQLException;
import java.util.Locale;

/**
 * description:this for BlobVo Class
 * Copyright (c) Huawei Technologies Co., Ltd. 2012-2021.
 *
 * @author Administrator
 * @version [openGauss_debug 0.0.1 2021/3/11]
 * @since 2021/3/11
 */
public class ByteaVo {
    public int id;
    public String val1;
    public byte[] descdata;
    
    public static String createColumns() {
        StringBuilder sb = new StringBuilder(128);
        sb.append("(");
        sb.append("id int,");
        sb.append("\n");
        sb.append("descdata bytea,");
        sb.append("\n");
        sb.append("val1 bytea");
        sb.append(")");
        return sb.toString();
    }
}
