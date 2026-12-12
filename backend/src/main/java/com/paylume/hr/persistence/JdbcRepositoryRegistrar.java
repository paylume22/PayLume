package com.paylume.hr.persistence;

import java.beans.Introspector;
import org.springframework.beans.factory.support.BeanDefinitionBuilder;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.beans.factory.support.BeanDefinitionRegistryPostProcessor;
import org.springframework.beans.BeansException;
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
            Resource[] resources = resolver.getResources("classpath*:com/paylume/hr/repository/*Repository.class");
            for (Resource resource : resources) {
                var classMetadata = metadataReaders.getMetadataReader(resource).getClassMetadata();
                if (!classMetadata.isInterface()) continue;
                String className = classMetadata.getClassName();
                Class<?> repositoryType = Class.forName(className);
                if (!JdbcRepository.class.isAssignableFrom(repositoryType)) continue;
                String simpleName = className.substring(className.lastIndexOf('.') + 1);
                String beanName = Introspector.decapitalize(simpleName);
                if (registry.containsBeanDefinition(beanName)) continue;
                registry.registerBeanDefinition(beanName, BeanDefinitionBuilder
                        .genericBeanDefinition(JdbcRepositoryFactoryBean.class)
                        .addPropertyValue("repositoryInterfaceName", className)
                        .getBeanDefinition());
            }
        } catch (Exception failure) {
            throw new IllegalStateException("Could not register JdbcClient repositories", failure);
        }
    }
}
