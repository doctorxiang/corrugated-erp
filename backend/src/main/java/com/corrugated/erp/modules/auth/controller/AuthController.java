package com.corrugated.erp.modules.auth.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.corrugated.erp.common.Result;
import com.corrugated.erp.modules.auth.entity.SysUser;
import com.corrugated.erp.modules.auth.mapper.SysUserMapper;
import com.corrugated.erp.security.JwtUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@RestController
@RequestMapping("/auth")
public class AuthController {
    @Autowired private SysUserMapper userMapper;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private RedisTemplate<String, Object> redisTemplate;

    @Data
    public static class LoginReq {
        private String username;
        private String password;
    }

    @PostMapping("/login")
    public Result<?> login(@RequestBody LoginReq req) {
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, req.getUsername()));
        if (user == null || user.getStatus() == 0) {
            return Result.fail(401, "账号不存在或已停用");
        }
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        if (!encoder.matches(req.getPassword(), user.getPassword())) {
            return Result.fail(401, "密码错误");
        }
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        // token 缓存到 Redis，便于登出失效与在线管理
        redisTemplate.opsForValue().set("erp:token:" + user.getId(), token, 24, TimeUnit.HOURS);

        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("userId", user.getId());
        data.put("username", user.getUsername());
        data.put("realName", user.getRealName());
        data.put("role", user.getRole());
        return Result.ok(data);
    }

    @PostMapping("/logout")
    public Result<?> logout(@RequestHeader(value = "Authorization", required = false) String auth) {
        if (auth != null && auth.startsWith("Bearer ")) {
            String token = auth.substring(7);
            try {
                Long userId = ((Number) jwtUtil.parseToken(token).get("userId")).longValue();
                redisTemplate.delete("erp:token:" + userId);
            } catch (Exception ignored) {}
        }
        return Result.ok();
    }

    @GetMapping("/health")
    public Result<?> health() {
        return Result.ok("ok");
    }
}
