package com.pathloom.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pathloom.common.BizException;
import com.pathloom.common.JwtUtil;
import com.pathloom.common.UserContext;
import com.pathloom.dto.AuthDtos;
import com.pathloom.entity.User;
import com.pathloom.mapper.UserMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private final UserMapper userMapper;
    private final MasteryService masteryService;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(UserMapper userMapper, MasteryService masteryService, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.masteryService = masteryService;
        this.jwtUtil = jwtUtil;
    }

    @Transactional
    public AuthDtos.LoginResp register(AuthDtos.RegisterReq req) {
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, req.username()));
        if (exists != null && exists > 0) {
            throw new BizException(409, "该用户名已被注册");
        }
        User user = new User();
        user.setUsername(req.username().trim());
        user.setPassword(encoder.encode(req.password()));
        user.setNickname(req.nickname() == null || req.nickname().isBlank()
                ? req.username().trim() : req.nickname().trim());
        user.setWeeklyHours(8);
        user.setPreference("图示优先");
        user.setOnboarded(0);
        user.setCreatedAt(LocalDateTime.now());
        userMapper.insert(user);
        masteryService.seed(user.getId());
        return new AuthDtos.LoginResp(jwtUtil.issue(user.getId(), user.getUsername()),
                AuthDtos.UserVo.of(user));
    }

    public AuthDtos.LoginResp login(AuthDtos.LoginReq req) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, req.username().trim())
                .last("limit 1"));
        if (user == null || !encoder.matches(req.password(), user.getPassword())) {
            throw new BizException(401, "用户名或密码不正确");
        }
        return new AuthDtos.LoginResp(jwtUtil.issue(user.getId(), user.getUsername()),
                AuthDtos.UserVo.of(user));
    }

    public AuthDtos.UserVo me() {
        return AuthDtos.UserVo.of(requireUser(UserContext.require()));
    }

    public AuthDtos.UserVo updateProfile(AuthDtos.ProfileReq req) {
        User user = requireUser(UserContext.require());
        if (req.nickname() != null && !req.nickname().isBlank()) {
            user.setNickname(req.nickname().trim());
        }
        if (req.major() != null) {
            user.setMajor(req.major().trim());
        }
        if (req.targetCourse() != null) {
            user.setTargetCourse(req.targetCourse().trim());
        }
        if (req.weeklyHours() != null) {
            user.setWeeklyHours(Math.max(1, Math.min(40, req.weeklyHours())));
        }
        if (req.preference() != null && !req.preference().isBlank()) {
            user.setPreference(req.preference().trim());
        }
        if (req.onboarded() != null) {
            user.setOnboarded(req.onboarded() ? 1 : 0);
        }
        userMapper.updateById(user);
        return AuthDtos.UserVo.of(user);
    }

    public User requireUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.unauthorized("账号不存在，请重新登录");
        }
        return user;
    }
}
