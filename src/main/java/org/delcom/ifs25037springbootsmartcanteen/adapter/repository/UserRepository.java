package org.delcom.ifs25037springbootsmartcanteen.adapter.repository;

import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IUserRepository;

import java.util.Optional;

public class UserRepository extends InMemoryRepository<User> implements IUserRepository {
    @Override
    protected Integer extractId(User entity) {
        return entity.getId();
    }

    @Override
    protected User assignId(User entity, Integer newId) {
        return entity.withId(newId);
    }

    @Override
    public synchronized Optional<User> findByUsername(String username) {
        return storage.values().stream()
                .filter(user -> user.getUsername().equals(username))
                .findFirst();
    }

    @Override
    public synchronized boolean existsByUsername(String username) {
        return storage.values().stream()
                .anyMatch(user -> user.getUsername().equals(username));
    }
}
