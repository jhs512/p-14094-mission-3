package com.ll.framework.ioc;

import com.ll.framework.ioc.annotations.*;
import com.ll.standard.util.Ut;
import lombok.SneakyThrows;
import org.reflections.Reflections;
import org.reflections.scanners.Scanners;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.reflections.util.ClasspathHelper;
import org.reflections.util.ConfigurationBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ApplicationContext {
    private static final Logger log = LoggerFactory.getLogger(ApplicationContext.class);
    private final String packageName;
    private Reflections reflections;
    private static final Map<String,Object> beans = new HashMap<>();

    public ApplicationContext(String basePackage) {
        packageName = basePackage;
    }

    @SneakyThrows
    public void init() {
        reflections = new Reflections(packageName);
        Set<Class<?>> allClasses = reflections.getTypesAnnotatedWith(Component.class);
        for(Class<?> clazz : allClasses){
            //추상클래스 및 인터페이스 가지고 bean을 만들 수 없기 때문에
            if (clazz.isInterface() || Modifier.isAbstract(clazz.getModifiers())) {
                continue;
            }
            createBean(clazz);
            for(Method method : clazz.getDeclaredMethods()){
                createMethodBean(clazz,method);
            }
        }


    }

    public <T> T genBean(String beanName) {
        Object bean = beans.get(beanName);
        return (T) bean;
    }

    @SneakyThrows
    public Object createBean(Class<?> clazz){
        String classKeyName = Ut.str.lcfirst(clazz.getSimpleName());
        if(beans.containsKey(classKeyName)){
            return beans.get(classKeyName);
        }

        //리플렉션만으로는 "이 생성자 파라미터가 어떤 필드(final 필드 포함)를 초기화하는 용도인지" 100% 확신할 수 없기 때문에,
        //관례적으로 파라미터 개수를 보고 판단
        Constructor<?> constructor = clazz.getDeclaredConstructors()[0];

        Class<?>[] parameterTypes = constructor.getParameterTypes();
        Object[] arguments = new Object[parameterTypes.length];
        for (int i = 0; i < parameterTypes.length; i++){
            Object bean = createBean(parameterTypes[i]);
            arguments[i] = bean;
        }

        Object bean = constructor.newInstance(arguments);
        beans.put(classKeyName,bean);
        return bean;
    }


    @SneakyThrows
    public Object createMethodBean(Class<?> clazz,Method method){
        String methodKeyName = Ut.str.lcfirst(method.getName());
        if (beans.containsKey(methodKeyName)){
            return beans.get(methodKeyName);
        }

        //method가 실행되는 위치의 Class instance
        //여기서는 @Configuration이 붙은 TestJacksonConfig instance
        Object ClassInstance = createBean(clazz);

        Class<?>[] parameterTypes = method.getParameterTypes();
        Object[] arguments = new Object[parameterTypes.length];
        for (int i = 0; i < parameterTypes.length; i++){
            //테스트 통과용으로 method인스턴스는 method인스턴스만을 인자로 받는다 가정
            //같은 Configuration안에서만 일어나는 일이라 가정.

            //여기서 requiredType은 JavaTimeModule 일 것이다.
            Class<?> requiredType = parameterTypes[i];

            //Fix : 전역적인 @Bean Class - method이름 Map을 가지고 여기서 method를 찾을 수 있어야 제대로 기능한다.
            Method targetMethod = null;
            for (Method m : clazz.getDeclaredMethods()) {
                //@bean, 그리고 returnType이 requiredType(JavaTimeModule)인 method를 필터링
                if (m.isAnnotationPresent(Bean.class) && m.getReturnType().equals(requiredType)) {
                    targetMethod = m;
                    break;
                }
            }
            //testBaseJavaTimeModule() 메서드를 "찾아" 인자로 넣어준다.
            arguments[i] = createMethodBean(clazz,targetMethod);
        }

        Object invocation =  method.invoke(ClassInstance,arguments);
        beans.put(
                Ut.str.lcfirst(method.getName()),
                invocation
        );

        return invocation;
    }
}



