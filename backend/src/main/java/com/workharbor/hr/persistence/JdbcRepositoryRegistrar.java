package com.workharbor.hr.persistence;

import java.beans.Introspector;
import org.springframework.beans.factory.FactoryBean;
import org.springframework.beans.factory.support.BeanDefinitionBuilder;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.context.annotation.ImportBeanDefinitionRegistrar;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.type.classreading.CachingMetadataReaderFactory;

public final class JdbcRepositoryRegistrar implements ImportBeanDefinitionRegistrar {
    @Override
    public void registerBeanDefinitions(AnnotationMetadata importingClassMetadata, BeanDefinitionRegistry registry) {
        try {
            var resolver = new PathMatchingResourcePatternResolver();
            var metadataReaders = new CachingMetadataReaderFactory(resolver);
            Resource[] resources = resolver.getResources("classpath*:com/workharbor/hr/repository/*Repository.class");
            for (Resource resource : resources) {
                var classMetadata = metadataReaders.getMetadataReader(resource).getClassMetadata();
                if (!classMetadata.isInterface()) continue;
                String className = classMetadata.getClassName();
                Class<?> repositoryType = Class.forName(className);
                if (!JdbcRepository.class.isAssignableFrom(repositoryType)) continue;
                String simpleName = className.substring(className.lastIndexOf('.') + 1);
                String beanName = Introspector.decapitalize(simpleName);
                if (registry.containsBeanDefinition(beanName)) continue;
                var definition = BeanDefinitionBuilder
                        .genericBeanDefinition(JdbcRepositoryFactoryBean.class)
                        .addConstructorArgValue(repositoryType)
                        .getBeanDefinition();
                // Spring can identify repository types during JPA startup before the proxy factory is initialized.
                definition.setAttribute(FactoryBean.OBJECT_TYPE_ATTRIBUTE, repositoryType);
                registry.registerBeanDefinition(beanName, definition);
            }
        } catch (Exception failure) {
            throw new IllegalStateException("Could not register JdbcClient repositories", failure);
        }
    }
}
