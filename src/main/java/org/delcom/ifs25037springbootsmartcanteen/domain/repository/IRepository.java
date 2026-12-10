package org.delcom.ifs25037springbootsmartcanteen.domain.repository;

import java.util.List;
import java.util.Optional;

public interface IRepository<T, I> {
    T save(T entity);

    Optional<T> findById(I id);

    List<T> findAll();

    void deleteById(I id);
}
