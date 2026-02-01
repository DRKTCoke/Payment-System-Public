<html xmlns="http://www.w3.org/1999/xhtml"><head><meta http-equiv="Content-Type" content="text/html; charset=UTF-8">

    <meta name="description" content="拿OFFER，支付中心">
    <meta name="copyright" content="YiKeZaiXian All Rights Reserved">
    <title>
        拿OFFER  - 支付
    </title>
    <link rel="shortcut icon" href="https://cdn-r-test.oss-cn-hangzhou.aliyuncs.com/pro/image/PC/favicon.ico" type="image/x-icon">
    <link type="text/css" rel="stylesheet" href="https://cdn-r-test.oss-cn-hangzhou.aliyuncs.com/pro/css/PC/common.css">
    <link type="text/css" rel="stylesheet" href="https://cdn-r-test.oss-cn-hangzhou.aliyuncs.com/pro/css/PC/pay.css">
    <link rel="stylesheet" type="text/css" href="https://cdn-r-test.oss-cn-hangzhou.aliyuncs.com/pro/js/layer.js/skin/layer.css">
    <script src="//hm.baidu.com/hm.js?46cc3ed972af5ab7679d72b93bd97a32"></script><script type="text/javascript" src="https://cdn-r-test.oss-cn-hangzhou.aliyuncs.com/pro/js/PC/jquery.min.js"></script>
    <script type="text/javascript" src="https://cdn-r-test.oss-cn-hangzhou.aliyuncs.com/pro/js/PC/common.js"></script>
    <link rel="stylesheet" href="https://www.naoffer.com/s/layer.js/skin/layer.css" id="layui_layer_skinlayercss" style=""></head>

<body class="backImage" style="zoom: 1;">
<div class="topR1" id="topBar">
    <div class="wrapper">
        <a href="https://www.naoffer.com" class="topR_logo2"></a>
        <div class="headerName">收银台</div>
        <div class="topR_login fr">
            <div class="per_box">
                <a href="https://www.naoffer.com/uCenter" class="person_center">
                    <img class="u_username_avatar" src="https://cdn-r-test.oss-cn-hangzhou.aliyuncs.com/pro/image/userImage/a7.jpg?t=0.5364809365446681">
                    <script type="text/javascript">
                        $(function () {
                                $(".u_username_avatar").attr("src", "https://cdn-r-test.oss-cn-hangzhou.aliyuncs.com/pro/image/userImage/a7.jpg?t=" + Math.random());
                            }
                        );
                    </script>
                    <span>二大爷</span>
                </a>
                <!-- 鼠标放在用户名上才出现 -->
                <ul class="top-nav-dropdown" style="display:none">
                    <li class="common_underline">
                        <a href="https://www.naoffer.com/uCenter">
                            <i class="zg-icon zg-icon-dd-home"></i>我的主页
                        </a>
                    </li>
                    <li class="common_no_underline">
                        <a href="/u/logout">
                            <i class="zg-icon zg-icon-dd-logout"></i>退出
                        </a>
                    </li>
                </ul>
            </div>

        </div>


    </div>
</div>

<div class="wrap">
    <div class="content">
        <div class="myorder_box">
            <div class="myorder">我的订单	</div>
        </div>
        <div class="course_project_box">
            <div class="course_project">
						    <span class="project_text">订单名称：${order.title}
						    </span>
            </div>
            <div class="money_box">
						    <span class="money">应付金额:						
						    </span>
                <span class="money_1">￥${order.amount}
						    </span>
            </div>
        </div>
<#--        <#list couponList as coupon>-->
<#--            ${coupon.couponNum} &nbsp; &nbsp; &nbsp;-->
<#--        </#list>-->
        <div class="myorder_box">
            <div class="myorder">支付方式</div>
            <p class="cut-off_rule"></p>
        </div>
        <div class="way_payment_box">
            <form>
                <div class="z_box">
                    <input type="radio" name="payway" value="zhifubao" channel="1" method="2" id="zfb" checked="">
                    <label for="zfb">
                        <div class="image_box">
                            <i class="zhifubao_image"></i>
                        </div>
                    </label>
                </div>

                <br>
                <div class="z_box">
                    <input type="radio" name="payway" value="weixin" channel="2" method="2" id="weixin" >
                    <label for="weixin">
                        <div class="image_box">
                            <i class="weixin_image"></i>
                        </div>
                    </label>
                </div>
            </form>
            <div class="money_box2">
            </div>
            <a class="go_payment">
                <span class="payment_text">去付款</span>
            </a>
            <input type="hidden" id="amount" value="${order.amount?c}" name="amount">
            <input type="hidden" id="orderId" value="${order.id?c}" name="orderId">
            <input type="hidden" id="userId" value="${order.userId}">
            <input type="hidden" id="couponNum" value="<#if couponList?? >couponList[0].couponNum</#if>" name="couponNum">
        </div>
    </div>
</div>

<div id="footer" style="background-color:white">
    <div class="footerdiv">
        <p>客服电子邮箱：service@rdaxue.com  &nbsp;&nbsp;  苏ICP备15035201号</p>
        <div class="copyright">
            <p>
                Powered by <a href="https://www.naoffer.com" target="_blank">南京易课信息技术有限公司</a> © 2014-2016
            </p>
        </div>
    </div>
</div>


<script>
    $(function () {
        $(".go_payment").click(function () {

            var a = $("input[name='payway']:checked");
            var channel = a.attr("channel");
            var method = a.attr("method");

            // 走正确入口：unipay -> engine -> channel
            $.ajax({
                type: "post",
                url: "/pay/unipay/ajax/toPay",
                data: {
                    "userId": $("#userId").val(),
                    "orderId": $("#orderId").val(),
                    "payChannel": channel,
                    "payMethod": method,
                    "payPlatform": 1000,
                    "amount": $("#amount").val(),
                    "couponNum": $("#couponNum").val()
                },
                success: function (resp) {
                    console.log(resp);

                    if (!resp || resp.success !== true) {
                        alert(resp && resp.msg ? resp.msg : "toPay failed");
                        return;
                    }

                    var payload = resp.data;
                    if (!payload) {
                        alert("empty pay data");
                        return;
                    }

                    // 1) 如果返回的是支付宝 formHtml（pageExecute 的 body），直接写入页面触发自动提交
                    if (typeof payload === "string" &&
                        (payload.indexOf("<form") !== -1 || payload.indexOf("<html") !== -1)) {
                        document.open();
                        document.write(payload);
                        document.close();
                        return;
                    }

                    // 2) 如果返回的是 URL，正常跳转
                    window.location.href = payload;
                },
                error: function (xhr) {
                    console.error(xhr);
                    alert("network error");
                }
            });

        });
    });
</script>


<script type="text/javascript" src="https://www.naoffer.com/s/layer.js/layer.js"></script>
</body></html>


