/*
 * Copyright 2013-2018 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.xiaodada.pay.controller;

import com.xiaodada.pay.controller.utils.CookieUtil;
import com.xiaodada.pay.controller.utils.UserUtils;
import com.xiaodada.pay.intf.DO.ResponseDO;
import com.xiaodada.pay.intf.UserService;
import com.xiaodada.pay.intf.constants.CookieConstant;
import com.xiaodada.pay.intf.constants.KeyConstant;
import com.xiaodada.pay.intf.entity.User;
import com.xiaodada.pay.intf.utils.security.MD5Signature;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;


@Controller
@RequestMapping("/u/login")
@Slf4j
public class LoginController extends BaseController{

    @Resource
    private UserService userService;

    /****
     * mvc page -> 展示登录页面
     * @return
     */
    @GetMapping("")
    public String showLogin(String callback, Model model, HttpServletRequest request) throws Exception {
        log.info("show login, callBack=:" + callback);
        //参数校验
        String call = StringUtils.isEmpty(callback)?INDEX_PAGE:callback;

        //判断一下已经登录，如果已经登录 -》 callback
        //判断用户是不是已经判断， -》callback
        int userId = UserUtils.dealuser(DOMAIN, request);
        if(userId != 0){
            //spring web  页面-》页面
            return "redirect:" + call;
        }

        model.addAttribute("callback", call);
        return "login";
    }


    @RequestMapping("/verify")
    @ResponseBody
    public ResponseDO verify(String userName, String password , HttpServletResponse response) throws Exception {
        log.info("userName = :" + userName + " password=:" + password);

        //1 通过userName来查询 user
        User user = userService.loadByName(userName);

        if(user == null){
            return ResponseDO.fail("用户不存在");
        }

        // 打印数据库存的密码
        log.info("数据库密码：" + user.getPassword());

        // 打印待签名字符串和计算的签名
        String toSignStr = (password == null ? "" : password) + KeyConstant.MD5_KEY;
        String calcSign = org.apache.commons.codec.digest.DigestUtils.md5Hex(toSignStr.getBytes("utf-8"));
        log.info("待签名字符串: " + toSignStr);
        log.info("计算签名: " + calcSign);

        if(StringUtils.equals(calcSign, user.getPassword())){
            //3 生成token cookie(后端)
            String token = user.getId() + "_" + MD5Signature.sign(user.getId() + "", KeyConstant.MD5_KEY);
            //前端 ->token
            CookieUtil.addCookie(CookieConstant.LOGIN_TOKEN, token, DOMAIN, response);
            return ResponseDO.success(token);
        }else{
            return ResponseDO.fail("用户名或密码不正确");
        }
    }


}
