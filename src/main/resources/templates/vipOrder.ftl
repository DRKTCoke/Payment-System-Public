<!doctype html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width,initial-scale=1" />
    <title>购买商品</title>
    <script src="https://apps.bdimg.com/libs/jquery/2.1.4/jquery.min.js"></script>

    <style>
        :root{
            --bg:#f6f7fb; --card:#fff; --text:#111; --muted:#667085;
            --line:#e9e9ee; --shadow: 0 10px 30px rgba(0,0,0,.06);
            --brand:#111; --danger:#b42318;
        }
        *{box-sizing:border-box;}
        body{
            margin:0;
            font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,Helvetica,Arial,"PingFang SC","Microsoft YaHei",sans-serif;
            background:var(--bg);
            color:var(--text);
        }
        a{color:inherit;text-decoration:none;}
        .topbar{
            background:#fff; border-bottom:1px solid var(--line);
        }
        .topbar .inner{
            max-width: 900px; margin:0 auto; padding:14px 16px;
            display:flex; align-items:center; justify-content:space-between; gap:10px;
        }
        .brand{font-weight:800;}
        .nav{display:flex; gap:10px; color:var(--muted); font-size:14px;}
        .nav a{padding:8px 10px; border-radius:10px;}
        .nav a:hover{background:#f2f4f7; color:#111;}
        .wrap{max-width:900px; margin: 26px auto; padding: 0 16px;}
        .card{
            background:var(--card);
            border:1px solid var(--line);
            border-radius:16px;
            padding:18px;
            box-shadow: var(--shadow);
        }
        .row{display:flex; gap:16px; align-items:center;}
        .pic{
            width:92px; height:92px; border-radius:14px;
            border:1px solid var(--line);
            background:#fff;
            overflow:hidden;
            flex:0 0 auto;
            display:flex; align-items:center; justify-content:center;
        }
        .pic img{width:100%; height:100%; object-fit:cover; display:block;}
        .meta{flex:1 1 auto; min-width:0;}
        .name{font-size:18px; font-weight:800; margin:0;}
        .desc{margin:6px 0 0; color:var(--muted); line-height:1.6; font-size:14px;}
        .priceBox{
            text-align:right; flex:0 0 auto;
            display:flex; flex-direction:column; gap:4px;
        }
        .priceLabel{font-size:12px; color:var(--muted);}
        .price{font-size:22px; font-weight:900;}
        .actions{
            margin-top:14px;
            display:flex; gap:10px; flex-wrap:wrap;
            justify-content:flex-end;
        }
        .btn{
            appearance:none;
            border:1px solid var(--line);
            background:#fff;
            padding:10px 14px;
            border-radius:12px;
            cursor:pointer;
            font-weight:800;
        }
        .btn.primary{background:var(--brand); color:#fff; border-color:var(--brand);}
        .btn.primary:disabled{opacity:.6; cursor:not-allowed;}
        .msg{
            margin-top:12px;
            font-size:13px;
            color:var(--muted);
            line-height:1.6;
        }
        .err{
            margin-top:12px;
            padding:10px 12px;
            border-radius:12px;
            border:1px solid #ffd0d0;
            background:#fff5f5;
            color:var(--danger);
            display:none;
        }
        @media (max-width: 620px){
            .row{flex-direction:column; align-items:flex-start;}
            .priceBox{text-align:left;}
            .actions{justify-content:flex-start;}
        }
    </style>
</head>
<body>

<div class="topbar">
    <div class="inner">
        <div class="brand">支付中心 · 购买商品</div>
        <div class="nav">
            <a href="/">首页</a>
            <a href="/vip/order/list">订单查询</a>
            <#if isLogin?? && isLogin>
                <a href="/u/logout">退出</a>
            <#else>
                <a href="/u/login">去登录</a>
            </#if>
        </div>
    </div>
</div>

<div class="wrap">
    <div class="card">
        <div class="row">
            <div class="pic">
                <img src="/static/image/OIP.jpg" alt="商品图">
            </div>

            <div class="meta">
                <p class="name">${goods!''}</p>
                <p class="desc">确认商品与金额后点击支付。在本地调试回调，请确保 notifyUrl/returnUrl 使用公网可达地址。</p>
            </div>

            <div class="priceBox">
                <div class="priceLabel">应付金额</div>
                <div class="price">¥ ${amount!0}</div>
            </div>
        </div>

        <div id="errBox" class="err"></div>

        <div class="actions">
            <button class="btn" type="button" onclick="location.href='/'">返回首页</button>
            <button id="payBtn" class="btn primary" type="button">立即支付</button>
        </div>

        <div class="msg">
<#--            小提示：如果你跳转到了 ngrok 域名，再点“返回首页/订单”却要重新登录，通常是因为 <b>域名变了导致 cookie(session) 不共享</b>。-->
            本地 127.0.0.1 和 ngrok 域名的 cookie 是两套。
        </div>
    </div>
</div>

<script>
    $(function () {
        var $btn = $("#payBtn");
        var $err = $("#errBox");

        function showErr(msg){
            $err.text(msg || "支付失败，请稍后重试").show();
        }

        $btn.on("click", function () {
            $err.hide().text("");

            // amount 这里用 Freemarker 注入数字，注意：amount 为空时要兜底
            var amount = Number("${amount!0}");
            if (!Number.isFinite(amount) || amount <= 0) {
                showErr("金额不合法：" + amount);
                return;
            }

            $btn.prop("disabled", true).text("发起中...");

            $.ajax({
                type: "post",
                url: "/vip/order/ajax/toPay",
                data: { "amount": amount },
                async: true,
                success: function (data) {
                    try {
                        if (data && data.success) {
                            // 后端返回的是订单号（或 payOrderId），按你原逻辑跳 /pay/order/{id}
                            location.href = "/pay/order/" + data.data;
                        } else {
                            showErr((data && data.msg) ? data.msg : "接口返回失败");
                        }
                    } catch(e){
                        showErr("响应处理异常：" + e);
                    }
                },
                error: function (xhr) {
                    showErr("网络/服务异常：" + (xhr.status || "") + " " + (xhr.statusText || ""));
                },
                complete: function () {
                    $btn.prop("disabled", false).text("立即支付");
                }
            });
        });
    });
</script>

</body>
</html>
