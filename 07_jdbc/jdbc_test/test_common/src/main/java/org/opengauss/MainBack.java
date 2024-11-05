package org.opengauss;/*
 * Copyright (c) Huawei Technologies Co., Ltd. 2012-2021. All rights reserved.
 */

import org.opengauss.mapper.JsonbMapper;
import org.opengauss.service.FactoryInstance;
import org.opengauss.vo.JsonbVo;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * description:this for Main Class
 * Copyright (c) Huawei Technologies Co., Ltd. 2012-2021.
 *
 * @author Administrator
 * @version [openGauss_debug 0.0.1 2021/3/9]
 * @since 2021/3/9
 */
public class MainBack {
    public static void main(String ... args) throws IOException {
        SqlSessionFactory sqlSessionFactory = FactoryInstance.INSTANCE.getSqlSessionFactory();
        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            JsonbMapper mapper = session.getMapper(JsonbMapper.class);
            JsonbVo vo = mapper.selectJsonb(2);
            System.out.println("vo=" + vo.toString());

            List<JsonbVo> allVos = mapper.selectJsonbAll();
            allVos.stream().forEach(curVo -> {
                System.out.println("vos=" + curVo.toString());
            });

            List<JsonbVo> allVos1 = session.selectList("selectJsonbAll");
            allVos1.stream().forEach(curVo1 -> {
                System.out.println("vos1=" + curVo1.toString());
            });

            Map<String, Object> allVos2 = session.selectMap("selectJsonbAll", "id");
            System.out.println(allVos2.size());

        }
        System.out.println("hello, world!");
    }
}
