package com.whxy.campusbooktrade2.controller;
import com.whxy.campusbooktrade2.common.R;
import com.whxy.campusbooktrade2.entity.OrderInfo;
import com.whxy.campusbooktrade2.service.OrderService;
import com.whxy.campusbooktrade2.vo.OrderVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
@RestController
@RequestMapping("/order")
public class OrderController {
    @Autowired
    private OrderService orderService;
    // 原有接口...
    @PostMapping("/create")
    public R<String> createOrder(@RequestBody OrderInfo orderInfo) {
        return orderService.createOrder(orderInfo);
    }
    @GetMapping("/my/{userId}")
    public R<List<OrderVo>> getMyOrders(
            @PathVariable Long userId,
            @RequestAttribute(value = "userId", required = false) Long currentUserId,
            @RequestAttribute(value = "role", required = false) String role
    ) {
        // 普通用户只能查看自己的订单，管理员可查看任意用户订单
        if (!"admin".equals(role) && !userId.equals(currentUserId)) {
            return R.fail("权限不足！只能查看自己的订单");
        }
        return orderService.getMyOrders(userId);
    }
    @PutMapping("/updateStatus/{orderId}")
    public R<String> updateOrderStatus(
            @PathVariable Long orderId,
            @RequestParam Integer status,
            @RequestAttribute(value = "userId", required = false) Long currentUserId,
            @RequestAttribute(value = "role", required = false) String role
    ) {
        try {
            OrderInfo order = orderService.getById(orderId);
            if (order == null) {
                return R.fail("订单不存在！");
            }
            if (!"admin".equals(role) && !currentUserId.equals(order.getUserId())) {
                return R.fail("权限不足！只能操作自己的订单");
            }
            order.setStatus(status);
            boolean updateSuccess = orderService.updateById(order);
            if (updateSuccess) {
                return R.ok("订单状态修改成功！");
            } else {
                return R.fail("订单状态修改失败，请重试！");
            }
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail("系统异常，修改失败：" + e.getMessage());
        }
    }
    // 删除订单：同时恢复书籍为上架状态
    @DeleteMapping("/delete/{orderId}")
    public R<String> deleteOrder(
            @PathVariable Long orderId,
            @RequestAttribute(value = "userId", required = false) Long currentUserId,
            @RequestAttribute(value = "role", required = false) String role
    ) {
        try {
            OrderInfo order = orderService.getById(orderId);
            if (order == null) {
                return R.fail("订单不存在，删除失败！");
            }
            if (!"admin".equals(role) && !currentUserId.equals(order.getUserId())) {
                return R.fail("权限不足！只能删除自己的订单");
            }
            return orderService.deleteOrder(orderId);
        } catch (Exception e) {
            e.printStackTrace();
            return R.fail("系统异常，删除失败：" + e.getMessage());
        }
    }
}