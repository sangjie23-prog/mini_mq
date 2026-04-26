package com.example.minimq.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Configuration
public class MqConfig {

    /**
     * 创建消息消费线程池
     * 核心线程数: 2
     * 最大线程数: 5
     * 空闲线程存活时间: 60秒
     * 队列容量: 100
     */
    @Bean
    public ThreadPoolExecutor messageConsumerThreadPool() {
        return new ThreadPoolExecutor(
                2,                                      // 核心线程数
                5,                                      // 最大线程数
                60,                                     // 空闲线程存活时间
                TimeUnit.SECONDS,                       // 时间单位
                new LinkedBlockingQueue<>(100),         // 阻塞队列
                new ThreadPoolExecutor.CallerRunsPolicy() // 拒绝策略：调用者运行
        );
    }
}
