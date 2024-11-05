/*
 * Copyright (c) Huawei Technologies Co.,Ltd. 2023. All rights reserved.
 */
package org.opengauss;

import org.apache.log4j.LogManager;
import org.apache.log4j.Logger;

/**
 * Title: the Log4J2Main class.
 * <p>
 * Description:
 *
 * @author justbk
 * @version [Tools 0.0.1, 2023/6/8]
 * @since 2023/6/8
 */
public class Log4J2Main {
    private static Logger log = LogManager.getLogger(Log4J2Main.class);
    public static void main(String ... args) {
        log.debug("debug");
        log.info("info");
        log.warn("warn");
        log.error("error");
    }
}
