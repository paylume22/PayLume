package com.workharbor.hr.persistence;

import org.springframework.beans.factory.FactoryBean;
import org.springframework.beans.factory.annotation.Autowired;

public final class JdbcRepositoryFactoryBean implements FactoryBean<Object> {
    private final Class<?> repositoryType;

    @Autowired
    private JdbcRepositoryFactory factory;

    public JdbcRepositoryFactoryBean(Class<?> repositoryType) {
        this.repositoryType = repositoryType;
    }

    @Override
    public Object getObject() {
        return factory.create(repositoryType);
    }

    @Override
    public Class<?> getObjectType() {
        return repositoryType;
    }

    @Override
    public boolean isSingleton() {
        return true;
    }
}
