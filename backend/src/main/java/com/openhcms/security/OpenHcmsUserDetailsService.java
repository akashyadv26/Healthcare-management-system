package com.openhcms.security;

import com.openhcms.user.entity.User;
import com.openhcms.user.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OpenHcmsUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public OpenHcmsUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public OpenHcmsUserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findWithAccessByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return OpenHcmsUserDetails.from(user);
    }

    @Transactional(readOnly = true)
    public OpenHcmsUserDetails loadById(Long userId) {
        User user = userRepository.findWithAccessById(userId)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return OpenHcmsUserDetails.from(user);
    }
}
