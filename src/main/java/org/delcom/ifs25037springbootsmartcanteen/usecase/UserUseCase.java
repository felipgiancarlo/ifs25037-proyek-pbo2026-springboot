package org.delcom.ifs25037springbootsmartcanteen.usecase;

import org.delcom.ifs25037springbootsmartcanteen.domain.PasswordHasher;
import org.delcom.ifs25037springbootsmartcanteen.domain.entity.User;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.EntityNotFoundException;
import org.delcom.ifs25037springbootsmartcanteen.domain.exception.ValidationException;
import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IUserRepository;

import java.util.List;

public class UserUseCase {
    private final IUserRepository userRepository;

    public UserUseCase(IUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<User> findAllUsers() {
        return userRepository.findAll();
    }

    public User findById(Integer userId) throws EntityNotFoundException {
        return userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Pengguna tidak ditemukan"));
    }

    public User updateProfile(Integer userId, String name, String newRawPassword)
            throws EntityNotFoundException, ValidationException {
        User current = findById(userId);
        if (name == null || name.isBlank()) {
            throw new ValidationException("Nama lengkap wajib diisi");
        }

        String updatedHash = current.getPasswordHash();
        if (newRawPassword != null && !newRawPassword.isBlank()) {
            if (newRawPassword.length() < 8) {
                throw new ValidationException("Password baru minimal 8 karakter");
            }
            updatedHash = PasswordHasher.hash(newRawPassword);
        }

        return userRepository.save(current.withProfile(name.trim(), updatedHash));
    }

    public User updatePhoto(Integer userId, String photoPath) throws EntityNotFoundException {
        User current = findById(userId);
        return userRepository.save(current.withPhotoPath(photoPath));
    }
}
