package com.whxy.campusbooktrade2.controller;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.whxy.campusbooktrade2.common.R;
import com.whxy.campusbooktrade2.entity.User;
import com.whxy.campusbooktrade2.service.UserService;
import com.whxy.campusbooktrade2.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
@RestController
@RequestMapping("/user")
public class UserController {
    @Autowired
    private UserService userService;
    @Autowired
    private JwtUtil jwtUtil;
    /**
     * 登录接口（补充role到Token）
     */
    @PostMapping("/login")
    public R<Map<String, Object>> login(@RequestBody User user) {
        // 1. 校验用户名密码（你的原有逻辑）
        User loginUser = userService.getOne(new LambdaQueryWrapper<User>().eq(User::getUsername, user.getUsername()));
        if (loginUser == null || !loginUser.getPassword().equals(user.getPassword())) {
            return R.fail("用户名或密码错误");
        }
        // 2. 生成含userId和role的Token
        String token = jwtUtil.generateToken(loginUser.getId(), loginUser.getRole());
        // 3. 返回Token+用户信息
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userId", loginUser.getId());
        result.put("username", loginUser.getUsername());
        result.put("role", loginUser.getRole()); // 返回角色给前端
        return R.ok(result);
    }

    /**
     * 注册接口（前端 register.html 请求 POST /user/register）
     * 长度限制与 user 表字段定义保持一致，避免超长输入触发数据库异常
     */
    @PostMapping("/register")
    public R<Map<String, Object>> register(@RequestBody User user) {
        if (user == null || user.getUsername() == null || user.getUsername().trim().isEmpty()
                || user.getPassword() == null || user.getPassword().trim().isEmpty()) {
            return R.fail("用户名和密码不能为空");
        }
        String username = user.getUsername().trim();
        String password = user.getPassword();
        String nickname = user.getNickname() == null ? "" : user.getNickname().trim();
        String phone = user.getPhone() == null ? "" : user.getPhone().trim();
        if (username.length() > 20) {
            return R.fail("用户名不能超过20个字符");
        }
        if (password.length() > 100) {
            return R.fail("密码不能超过100个字符");
        }
        if (nickname.length() > 20) {
            return R.fail("昵称不能超过20个字符");
        }
        if (phone.length() > 11) {
            return R.fail("手机号不能超过11位");
        }
        // 用户名唯一性校验
        User exists = userService.getOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (exists != null) {
            return R.fail("用户名已存在");
        }
        user.setUsername(username);
        user.setPassword(password);
        user.setNickname(nickname.isEmpty() ? null : nickname);
        user.setPhone(phone.isEmpty() ? null : phone);
        user.setId(null);
        user.setRole("user");
        user.setCreateTime(new Date());
        userService.save(user);
        // 不回传密码，避免明文凭据出现在响应报文中
        Map<String, Object> result = new HashMap<>();
        result.put("id", user.getId());
        result.put("username", user.getUsername());
        result.put("nickname", user.getNickname());
        result.put("role", user.getRole());
        return R.ok(result);
    }
}