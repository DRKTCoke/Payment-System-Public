<!doctype html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width,initial-scale=1" />
    <title>登录</title>

    <script src="https://apps.bdimg.com/libs/jquery/2.1.4/jquery.min.js"></script>

    <style>
        :root{
            --bg1:#f5f7fb;
            --bg2:#eef2ff;
            --card:#ffffff;
            --text:#111827;
            --muted:#6b7280;
            --line:#e5e7eb;
            --primary:#2563eb;
            --primary2:#1d4ed8;
            --shadow: 0 16px 40px rgba(17,24,39,.10);
            --radius: 18px;
        }
        *{ box-sizing: border-box; }
        body{
            margin:0;
            font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,Helvetica,Arial,"PingFang SC","Microsoft YaHei",sans-serif;
            color:var(--text);
            background: radial-gradient(1200px 600px at 20% 20%, var(--bg2), transparent 60%),
            radial-gradient(900px 500px at 80% 10%, #e0f2fe, transparent 60%),
            linear-gradient(180deg, var(--bg1), #ffffff);
            min-height:100vh;
            display:flex;
            align-items:center;
            justify-content:center;
            padding: 28px 16px;
        }
        .shell{
            width: min(1100px, 100%);
            display:grid;
            grid-template-columns: 1.35fr 1fr;
            gap: 22px;
            align-items: stretch;
        }
        .panel{
            background: var(--card);
            border: 1px solid var(--line);
            border-radius: var(--radius);
            box-shadow: var(--shadow);
            overflow:hidden;
        }

        /* ===== 左侧轮播 ===== */
        .hero{
            position:relative;
            min-height: 520px;
            background: #0b1220;
        }
        .hero .slides{
            height:100%;
            position:relative;
        }
        .hero .slide{
            position:absolute;
            inset:0;
            opacity:0;
            transition: opacity .45s ease;
            background-size: cover;
            background-position:center;
            transform: scale(1.02);
        }
        .hero .slide.active{ opacity:1; }
        .hero::after{
            content:"";
            position:absolute;
            inset:0;
            background: linear-gradient(90deg, rgba(0,0,0,.40), rgba(0,0,0,.05) 60%, rgba(0,0,0,0));
            pointer-events:none;
        }
        .hero .overlay{
            position:absolute;
            left: 22px;
            bottom: 22px;
            right: 22px;
            color:#fff;
            z-index:2;
        }
        .hero h1{
            margin:0 0 8px;
            font-size: 26px;
            letter-spacing:.5px;
        }
        .hero p{
            margin:0;
            color: rgba(255,255,255,.85);
            line-height: 1.6;
            font-size: 14px;
            max-width: 520px;
        }
        .dots{
            position:absolute;
            left: 22px;
            top: 22px;
            display:flex;
            gap:8px;
            z-index:3;
        }
        .dot{
            width: 9px;
            height: 9px;
            border-radius: 999px;
            background: rgba(255,255,255,.35);
            border: 1px solid rgba(255,255,255,.35);
            cursor:pointer;
        }
        .dot.active{
            background: rgba(255,255,255,.95);
            border-color: rgba(255,255,255,.95);
        }

        /* ===== 右侧登录卡片 ===== */
        .auth{
            padding: 26px 24px;
            display:flex;
            flex-direction:column;
            gap: 14px;
        }
        .brand{
            display:flex;
            align-items:center;
            gap: 12px;
            margin-bottom: 4px;
        }
        .logo{
            width: 40px;
            height: 40px;
            border-radius: 12px;
            background: linear-gradient(135deg, var(--primary), #22c55e);
            box-shadow: 0 10px 22px rgba(37,99,235,.20);
        }
        .brand .t{
            display:flex;
            flex-direction:column;
            gap:2px;
        }
        .brand .t strong{
            font-size: 18px;
        }
        .brand .t span{
            font-size: 12px;
            color: var(--muted);
        }

        .form{
            display:flex;
            flex-direction:column;
            gap: 12px;
            margin-top: 6px;
        }
        .field label{
            display:block;
            font-size: 12px;
            color: var(--muted);
            margin-bottom: 6px;
        }
        .input{
            width:100%;
            border: 1px solid var(--line);
            border-radius: 12px;
            padding: 12px 12px;
            outline:none;
            font-size: 14px;
            transition: border-color .15s ease, box-shadow .15s ease;
            background:#fff;
        }
        .input:focus{
            border-color: rgba(37,99,235,.55);
            box-shadow: 0 0 0 4px rgba(37,99,235,.12);
        }

        /* 简易滑块验证（占位版，不用素材库） */
        .captcha{
            border: 1px dashed var(--line);
            border-radius: 12px;
            padding: 12px;
            background: #fafcff;
        }
        .captcha .row{
            display:flex;
            align-items:center;
            justify-content:space-between;
            gap: 10px;
        }
        .captcha .tip{
            font-size: 12px;
            color: var(--muted);
        }
        .captcha .ok{
            font-size: 12px;
            color: #16a34a;
            display:none;
        }
        .captcha input[type="range"]{
            width:100%;
        }

        .actions{
            display:flex;
            align-items:center;
            justify-content:space-between;
            gap: 10px;
            margin-top: 2px;
        }
        .remember{
            display:flex;
            align-items:center;
            gap:8px;
            font-size: 12px;
            color: var(--muted);
            user-select:none;
        }
        .btn{
            width:100%;
            border:none;
            border-radius: 12px;
            padding: 12px 14px;
            background: var(--primary);
            color:#fff;
            font-weight: 700;
            cursor:pointer;
            transition: transform .05s ease, background .15s ease;
        }
        .btn:hover{ background: var(--primary2); }
        .btn:active{ transform: translateY(1px); }
        .btn[disabled]{
            opacity: .65;
            cursor:not-allowed;
        }

        .error{
            display:none;
            padding: 10px 12px;
            border-radius: 12px;
            border: 1px solid #fecaca;
            background:#fff5f5;
            color:#b91c1c;
            font-size: 13px;
            line-height: 1.5;
        }

        .foot{
            margin-top:auto;
            display:flex;
            justify-content:space-between;
            gap:10px;
            color: var(--muted);
            font-size: 12px;
            border-top: 1px solid var(--line);
            padding-top: 12px;
        }

        @media (max-width: 980px){
            .shell{ grid-template-columns: 1fr; }
            .hero{ min-height: 320px; }
        }
    </style>
</head>

<body>
<input type="hidden" id="callback" value="${callback!""}">

<div class="shell">
    <!-- 左侧轮播 -->
    <div class="panel hero" aria-label="banner">
        <div class="dots" id="dots"></div>

        <div class="slides" id="slides">
            <!-- 你可以把下面三张图换成你自己的静态资源地址 -->
            <div class="slide active" style="background-image:url('/static/image/pic1.jpg');"></div>
            <div class="slide" style="background-image:url('https://images.unsplash.com/photo-1522202176988-66273c2fd55f?auto=format&fit=crop&w=1600&q=80');"></div>
            <div class="slide" style="background-image:url('https://images.unsplash.com/photo-1523580846011-d3a5bc25702b?auto=format&fit=crop&w=1600&q=80');"></div>
        </div>

        <div class="overlay">
            <h1>支付中心 · 支付接口</h1>
            <#-- <p>建议在开发阶段：notifyUrl/returnUrl 走公网（ngrok），其余页面仍走本地。你也可以后续用统一域名解决 cookie/session 丢失问题。</p> -->
        </div>
    </div>

    <!-- 右侧登录 -->
    <div class="panel auth">
        <div class="brand">
            <div class="logo"></div>
            <div class="t">
                <strong>用户登录</strong>
                <span>请输入账号与密码</span>
            </div>
        </div>

        <div class="error" id="errBox"></div>

        <div class="form">
            <div class="field">
                <label for="userName">用户名</label>
                <input class="input" id="userName" autocomplete="username" placeholder="请输入用户名" />
            </div>

            <div class="field">
                <label for="password">密码</label>
                <input class="input" id="password" type="password" autocomplete="current-password" placeholder="请输入密码" />
            </div>

            <!-- 占位滑块验证：不用素材库 -->
            <div class="captcha" id="captchaBox">
                <div class="row" style="margin-bottom:8px;">
                    <div class="tip" id="capTip">向右拖动滑块完成验证</div>
                    <div class="ok" id="capOk">已验证 ✓</div>
                </div>
                <input id="capRange" type="range" min="0" max="100" value="0" />
            </div>

            <div class="actions">
                <label class="remember">
                    <input type="checkbox" id="rememberMe" />
                    记住我（仅前端占位）
                </label>
            </div>

            <button class="btn" id="loginBtn" disabled>登录</button>
        </div>

        <div class="foot">
            <div>© ${.now?string('yyyy')} 支付中心</div>
            <div class="mono">v1.0</div>
        </div>
    </div>
</div>

<script>
    (function(){
        // ===== 左侧轮播 =====
        var slides = Array.prototype.slice.call(document.querySelectorAll("#slides .slide"));
        var dotsWrap = document.getElementById("dots");
        var idx = 0;
        var timer = null;

        function renderDots(){
            dotsWrap.innerHTML = "";
            slides.forEach(function(_, i){
                var d = document.createElement("div");
                d.className = "dot" + (i===idx ? " active" : "");
                d.addEventListener("click", function(){ go(i); });
                dotsWrap.appendChild(d);
            });
        }

        function go(i){
            idx = i;
            slides.forEach(function(s, k){
                if(k===idx) s.classList.add("active");
                else s.classList.remove("active");
            });
            renderDots();
        }

        function start(){
            stop();
            timer = setInterval(function(){
                go((idx + 1) % slides.length);
            }, 4500);
        }
        function stop(){ if(timer) clearInterval(timer); }

        renderDots();
        start();

        // ===== 右侧登录：滑块验证 =====
        var capRange = document.getElementById("capRange");
        var capTip = document.getElementById("capTip");
        var capOk = document.getElementById("capOk");
        var loginBtn = document.getElementById("loginBtn");
        var verified = false;

        function setVerified(ok){
            verified = ok;
            if(ok){
                capTip.style.display = "none";
                capOk.style.display = "block";
                loginBtn.disabled = false;
            }else{
                capTip.style.display = "block";
                capOk.style.display = "none";
                loginBtn.disabled = true;
            }
        }

        capRange.addEventListener("input", function(){
            if(Number(capRange.value) >= 98){
                setVerified(true);
                capRange.value = 100;
            }else{
                setVerified(false);
            }
        });

        // ===== 登录请求 =====
        var $err = $("#errBox");
        function showErr(msg){
            $err.text(msg).show();
        }
        function hideErr(){
            $err.hide().text("");
        }

        function doLogin(){
            hideErr();
            if(!verified){
                showErr("请先完成滑块验证。");
                return;
            }
            var name = $("#userName").val();
            var password = $("#password").val();
            if(!name || !password){
                showErr("用户名和密码不能为空。");
                return;
            }

            $("#loginBtn").prop("disabled", true).text("登录中...");

            $.ajax({
                type : "post",
                url : "/u/login/verify",
                data : {"userName":name,"password":password},
                async : false,
                success : function(data){
                    if (data && data.success){
                        var call = $("#callback").val();
                        if(!call || call.trim() === ""){
                            // 没有回跳地址就回首页
                            window.location.href = "/";
                        }else{
                            window.location.href = call;
                        }
                    }else{
                        showErr((data && data.msg) ? data.msg : "登录失败，请重试。");
                        // 失败后重置滑块（更像真实验证码）
                        capRange.value = 0;
                        setVerified(false);
                    }
                },
                error: function(){
                    showErr("网络异常或服务不可用。");
                    capRange.value = 0;
                    setVerified(false);
                },
                complete: function(){
                    $("#loginBtn").text("登录");
                    if(!verified) $("#loginBtn").prop("disabled", true);
                }
            });
        }

        $("#loginBtn").click(doLogin);
        $("#password").on("keydown", function(e){
            if(e.key === "Enter") doLogin();
        });
    })();
</script>
</body>
</html>
