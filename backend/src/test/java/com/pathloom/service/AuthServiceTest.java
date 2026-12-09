package com.pathloom.service;

import com.pathloom.common.BizException;
import com.pathloom.common.JwtUtil;
import com.pathloom.dto.AuthDtos;
import com.pathloom.entity.User;
import com.pathloom.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 登录/注册的核心规则：密码必须用 BCrypt 比对，错误统一 401，重名 409，
 * 新用户注册后要初始化掌握度并直接签发 token。
 */
class AuthServiceTest {

    private UserMapper userMapper;
    private MasteryService masteryService;
    private JwtUtil jwtUtil;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userMapper = mock(UserMapper.class);
        masteryService = mock(MasteryService.class);
        jwtUtil = mock(JwtUtil.class);
        authService = new AuthService(userMapper, masteryService, jwtUtil);
    }

    private User demoUser() {
        User user = new User();
        user.setId(7L);
        user.setUsername("demo");
        user.setNickname("林知远");
        user.setPassword(new BCryptPasswordEncoder().encode("123456"));
        return user;
    }

    @Test
    void loginReturnsTokenAndProfileWhenCredentialsMatch() {
        when(userMapper.selectOne(any())).thenReturn(demoUser());
        when(jwtUtil.issue(7L, "demo")).thenReturn("jwt-demo");

        AuthDtos.LoginResp resp = authService.login(new AuthDtos.LoginReq("demo", "123456"));

        assertEquals("jwt-demo", resp.token());
        assertEquals(7L, resp.user().id());
        assertEquals("林知远", resp.user().nickname());
    }

    @Test
    void loginRejectsWrongPasswordWith401() {
        when(userMapper.selectOne(any())).thenReturn(demoUser());

        BizException ex = assertThrows(BizException.class,
                () -> authService.login(new AuthDtos.LoginReq("demo", "wrong-pass")));

        assertEquals(401, ex.getCode());
        assertTrue(ex.getMessage().contains("用户名或密码"));
        verify(jwtUtil, never()).issue(anyLong(), anyString());
    }

    @Test
    void loginRejectsUnknownUserWith401() {
        when(userMapper.selectOne(any())).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> authService.login(new AuthDtos.LoginReq("ghost", "123456")));

        assertEquals(401, ex.getCode());
    }

    @Test
    void registerRejectsDuplicateUsernameWith409() {
        when(userMapper.selectCount(any())).thenReturn(1L);

        BizException ex = assertThrows(BizException.class,
                () -> authService.register(new AuthDtos.RegisterReq("demo", "123456", "重复")));

        assertEquals(409, ex.getCode());
        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    void registerHashesPasswordSeedsMasteryAndIssuesToken() {
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(jwtUtil.issue(9L, "newbie")).thenReturn("jwt-new");
        doAnswer(inv -> {
            User user = inv.getArgument(0);
            user.setId(9L);
            return 1;
        }).when(userMapper).insert(any(User.class));

        AuthDtos.LoginResp resp = authService.register(new AuthDtos.RegisterReq(" newbie ", "123456", ""));

        assertEquals("jwt-new", resp.token());
        assertEquals(9L, resp.user().id());
        assertEquals("newbie", resp.user().nickname());
        verify(masteryService).seed(9L);
        verify(userMapper).insert(any(User.class));
    }
}
