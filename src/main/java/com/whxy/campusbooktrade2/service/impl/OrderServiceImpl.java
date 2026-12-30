package com.whxy.campusbooktrade2.service.impl;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.whxy.campusbooktrade2.common.R;
import com.whxy.campusbooktrade2.entity.Book;
import com.whxy.campusbooktrade2.entity.OrderInfo;
import com.whxy.campusbooktrade2.mapper.OrderMapper;
import com.whxy.campusbooktrade2.service.BookService;
import com.whxy.campusbooktrade2.service.OrderService;
import com.whxy.campusbooktrade2.vo.OrderVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.List;
import java.util.Random;
@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, OrderInfo>
        implements OrderService {
    // 注入 BookService 用来下架/恢复书籍
    @Autowired
    private BookService bookService;

    /**
     * 获取当前登录用户ID（由 JwtInterceptor 写入 request 属性）
     */
    private Long getCurrentUserId() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return null;
        }
        return (Long) attributes.getRequest().getAttribute("userId");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R<String> createOrder(OrderInfo orderInfo) {
        Long currentUserId = getCurrentUserId();
        if (currentUserId == null) {
            return R.fail("未登录，请重新登录");
        }
        if (orderInfo == null || orderInfo.getBookId() == null) {
            return R.fail("书籍ID不能为空");
        }
        // 订单归属以 Token 为准，防止伪造 userId 下单
        orderInfo.setUserId(currentUserId);

        Book book = bookService.getById(orderInfo.getBookId());
        if (book == null) {
            return R.fail("书籍不存在");
        }
        // 逻辑校验：不能购买自己发布的书
        if (book.getUserId() != null && book.getUserId().equals(currentUserId)) {
            return R.fail("不能购买自己发布的书籍");
        }
        // 只有上架书籍可被下单
        if (book.getStatus() == null || book.getStatus() != 1) {
            return R.fail("该书籍已下架，无法下单");
        }

        String orderNo = System.currentTimeMillis() + "" + new Random().nextInt(1000);
        orderInfo.setOrderNo(orderNo);
        orderInfo.setStatus(1);
        orderInfo.setCreateTime(new Date());
        if (!save(orderInfo)) {
            return R.fail("下单失败");
        }
        // 下单后自动下架书籍（0=已下架），异常时由事务回滚
        book.setStatus(0);
        bookService.updateById(book);
        return R.ok("下单成功！订单号：" + orderNo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public R<String> deleteOrder(Long orderId) {
        OrderInfo order = getById(orderId);
        if (order == null) {
            return R.fail("订单不存在，删除失败！");
        }
        // 已支付订单不允许删除
        if (Integer.valueOf(2).equals(order.getStatus())) {
            return R.fail("已支付的订单不允许删除！");
        }
        // 与下单时的下架操作成对：删除订单后恢复书籍上架状态
        if (order.getBookId() != null) {
            Book book = bookService.getById(order.getBookId());
            if (book != null && Integer.valueOf(0).equals(book.getStatus())) {
                book.setStatus(1);
                bookService.updateById(book);
            }
        }
        if (!removeById(orderId)) {
            return R.fail("订单删除失败，请重试！");
        }
        return R.ok("订单删除成功，书籍已重新上架！");
    }

    @Override
    public R<List<OrderVo>> getMyOrders(Long userId) {
        List<OrderVo> orderList = baseMapper.selectMyOrdersWithBookName(userId);return R.ok(orderList);
    }
}