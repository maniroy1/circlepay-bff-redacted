package com.tapup.user_bff.security.jwt;

import com.tapup.user_bff.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class JwtTokenService {

    private final UserService userService;

    private final JwtTokenManager jwtTokenManager;

    private final AuthenticationManager authenticationManager;

//    public LoginResponse getLoginResponse(LoginRequest loginRequest) {
//
//        final String username = loginRequest.getUserName();
//        final String password = loginRequest.getPassword();
//
//        final UsernamePasswordAuthenticationToken usernamePasswordAuthenticationToken = new UsernamePasswordAuthenticationToken(username, password);
//
//        authenticationManager.authenticate(usernamePasswordAuthenticationToken);
//
//        final AuthenticatedUserDto authenticatedUserDto = userService.findAuthenticatedUserByUsername(username);
//
//        final User user = UserMapper.INSTANCE.convertToUser(authenticatedUserDto);
//        final String token = jwtTokenManager.generateToken(user);
//
//        log.info("{} has successfully logged in!", user.getUserName());
//
//        return new LoginResponse(token);
//    }

}

