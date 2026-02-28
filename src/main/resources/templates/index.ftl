<!doctype html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width,initial-scale=1" />
    <title>拿OFFER - 控制台</title>
    <style>
        :root{
            --bg:#f6f7fb; --card:#fff; --text:#111; --muted:#667085;
            --line:#e9e9ee; --shadow: 0 10px 30px rgba(0,0,0,.06);
            --brand:#111; --brand2:#3b82f6;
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
            position:sticky; top:0; z-index:10;
            background:#fff; border-bottom:1px solid var(--line);
        }
        .topbar .inner{
            max-width: 1080px; margin:0 auto; padding:14px 18px;
            display:flex; align-items:center; justify-content:space-between; gap:12px;
        }
        .brand{
            display:flex; align-items:center; gap:10px; font-weight:800;
            letter-spacing:.3px;
        }
        .brand .logo{
            width:34px;height:34px;border-radius:10px;
            background:linear-gradient(135deg,#111,#444);
            box-shadow: 0 8px 18px rgba(0,0,0,.12);
        }
        .nav{
            display:flex; align-items:center; gap:10px; flex-wrap:wrap;
            color:var(--muted); font-size:14px;
        }
        .nav a{
            padding:8px 10px; border-radius:10px;
        }
        .nav a:hover{background:#f2f4f7; color:#111;}
        .wrap{max-width:1080px; margin: 28px auto; padding: 0 18px;}
        .hero{
            display:flex; align-items:flex-end; justify-content:space-between; gap:14px;
            margin-bottom:16px;
        }
        .hero h1{margin:0; font-size:24px;}
        .hero p{margin:6px 0 0; color:var(--muted); line-height:1.6;}
        .grid{
            display:grid;
            grid-template-columns: repeat(3, minmax(0, 1fr));
            gap:14px;
            margin-top:14px;
        }
        .card{
            background:var(--card);
            border:1px solid var(--line);
            border-radius:16px;
            padding:16px;
            box-shadow: var(--shadow);
            transition: transform .12s ease, box-shadow .12s ease;
            min-height: 140px;
            display:flex; flex-direction:column; gap:10px;
        }
        .card:hover{
            transform: translateY(-2px);
            box-shadow: 0 14px 40px rgba(0,0,0,.08);
        }
        .tag{
            display:inline-flex; align-items:center; gap:8px;
            font-size:12px; color:var(--muted);
            padding:4px 10px; border-radius:999px;
            border:1px solid var(--line);
            width: fit-content;
        }
        .card h3{margin:0; font-size:18px;}
        .card p{margin:0; color:var(--muted); line-height:1.6; font-size:14px;}
        .btnRow{margin-top:auto; display:flex; gap:10px; flex-wrap:wrap;}
        .btn{
            display:inline-flex; align-items:center; justify-content:center;
            padding:10px 12px; border-radius:12px;
            border:1px solid var(--line);
            background:#fff; font-weight:700; cursor:pointer;
        }
        .btn.primary{background:var(--brand); color:#fff; border-color:var(--brand);}
        .btn.primary:hover{opacity:.92;}
        .btn.ghost:hover{background:#f2f4f7;}
        .footer{
            margin:18px 0 30px;
            color:var(--muted);
            font-size:12px;
            display:flex; justify-content:space-between; gap:10px; flex-wrap:wrap;
        }
        @media (max-width: 920px){
            .grid{grid-template-columns: 1fr; }
            .hero{align-items:flex-start; flex-direction:column;}
        }
    </style>
</head>
<body>

<div class="topbar">
    <div class="inner">
        <div class="brand">
            <div class="logo"></div>
            <div>支付中心 · 模拟业务端</div>
        </div>

        <div class="nav">
            <a href="/vip/order/list">我的订单</a>
            <a href="/class/order/pay">购买课程</a>
            <a href="/vip/order/toPay">会员卡</a>
            <#if isLogin?? && isLogin>
                <a href="/u/logout">退出</a>
            <#else>
                <a href="/u/login">去登录</a>
            </#if>
        </div>
    </div>
</div>

<div class="wrap">
    <div class="hero">
        <div>
            <h1>控制台</h1>
<#--            <p>这里是你本地环境的功能入口。建议把常用入口放在首页，调试效率会高很多。</p>-->
        </div>
    </div>

    <div class="grid">
        <div class="card">
            <div class="tag">📦 课程订单</div>
            <h3>购买课程</h3>
<#--            <p>进入课程订单支付流程，验证下单 → 支付 → 回调链路。</p>-->
            <div class="btnRow">
                <a class="btn primary" href="/class/order/pay">进入</a>
<#--                <a class="btn ghost" href="/pay/order/list">订单列表（如果有）</a>-->
            </div>
        </div>

        <div class="card">
            <div class="tag">💳 会员</div>
            <h3>购买会员卡</h3>
            <p>快速验证会员商品下单与支付流程（适合做最短链路测试）。</p>
            <div class="btnRow">
                <a class="btn primary" href="/vip/order/toPay">进入</a>
            </div>
        </div>

        <div class="card">
            <div class="tag">👤 账号</div>
            <h3>登录 / 退出</h3>
<#--            <p>本地调试经常会丢 session，先把登录入口放显眼点。</p>-->
            <div class="btnRow">
                <#if isLogin?? && isLogin>
                    <a class="btn primary" href="/u/logout">退出</a>
                <#else>
                    <a class="btn primary" href="/u/login">去登录</a>
                </#if>
<#--                <a class="btn ghost" href="/u/logout">退出（如果有）</a>-->
            </div>
        </div>
    </div>

    <div class="footer">
<#--        <div>提示：如果你用了 ngrok 作为 notify/return，浏览器访问要用同一个域名，否则 session/cookie 会断。</div>-->
        <div>© 前置模拟业务端</div>
    </div>
</div>

</body>
</html>
