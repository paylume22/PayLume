package com.paylume.hr.persistence;

import org.springframework.beans.factory.FactoryBean;
import org.springframework.beans.factory.annotation.Autowired;

public final class JdbcRepositoryFactoryBean implements FactoryBean<Object> {
    private String repositoryInterfaceName;

    @Autowired
    private JdbcRepositoryFactory factory;

    public void setRepositoryInterfaceName(String repositoryInterfaceName) {
        this.repositoryInterfaceName = repositoryInterfaceName;
    }

    @Override
    public Object getObject() throws Exception {
        Class<?> repositoryType = repositoryType();
        return factory.create(repositoryType);
    }

    @Override
    public Class<?> getObjectType() {
        try {
            return repositoryType();
        } catch (ClassNotFoundException failure) {
            return null;
        }
    }

    @Override
    public boolean isSingleton() {
        return true;
    }

    private Class<?> repositoryType() throws ClassNotFoundException {
        return Class.forName(repositoryInterfaceName);
    }
}
