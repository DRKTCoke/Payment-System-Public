package com.xiaodada.pay.controller;

import com.xiaodada.pay.controller.utils.CookieUtil;
import com.xiaodada.pay.intf.constants.CookieConstant;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import javax.servlet.http.HttpServletResponse;

@Controller
@RequestMapping("/u")
public class LogoutController extends BaseController {

    @GetMapping("/logout")
    public String logout(HttpServletResponse response) {
        CookieUtil.removeCookie(CookieConstant.LOGIN_TOKEN, DOMAIN, response);
        return "redirect:/";
    }
}
