package com.ll.framework.ioc;

import lombok.Getter;

import java.lang.reflect.Method;

/**
 * bean 설계도
 * @Component:  생성자 기반
 * @Bean:       메서드 기반
 */
@Getter
public class BeanDefinition {
    private final Class<?> beanClass;
    // @Bean용
    private final Object factoryInstance;   //@configuration 달린 클래스
    private final Method factoryMethod;     //그 안에@Bean달린 메서드

    public BeanDefinition(Class<?> beanClass) {
        this(beanClass, null, null);
    }

    // @Bean용
    public BeanDefinition(Class<?> beanClass, Object factoryInstance, Method factoryMethod) {
        this.beanClass = beanClass;
        this.factoryInstance = factoryInstance;
        this.factoryMethod = factoryMethod;
    }

    public boolean isFactoryMethod() {
        return factoryMethod != null;
    }
}
