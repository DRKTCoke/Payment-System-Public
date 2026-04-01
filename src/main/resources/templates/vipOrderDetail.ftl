<!doctype html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <meta name="viewport" content="width=device-width,initial-scale=1"/>
    <title>业务订单详情</title>
    <style>
        :root{
            --bg:#f6f7fb; --card:#fff; --text:#111; --muted:#667085;
            --line:#e9e9ee; --shadow:0 10px 30px rgba(0,0,0,.06);
            --ok:#16794c; --pending:#9a5b00;
        }
        *{box-sizing:border-box;}
        body{
            margin:0;
            font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,Helvetica,Arial,"PingFang SC","Microsoft YaHei",sans-serif;
            background:var(--bg);
            color:var(--text);
        }
        .topbar{background:#fff; border-bottom:1px solid var(--line);}
        .topbar .inner{
            max-width:920px; margin:0 auto; padding:14px 16px;
            display:flex; align-items:center; justify-content:space-between; gap:10px;
        }
        .brand{font-weight:800;}
        .nav{display:flex; gap:10px; color:var(--muted); font-size:14px;}
        .nav a{padding:8px 10px; border-radius:10px; text-decoration:none; color:inherit;}
        .nav a:hover{background:#f2f4f7; color:#111;}

        .wrap{max-width:920px; margin:26px auto; padding:0 16px;}
        .card{
            background:var(--card); border:1px solid var(--line); border-radius:16px;
            padding:18px; box-shadow:var(--shadow);
        }
        .hero{display:flex; gap:16px; align-items:center;}
        .pic{
            width:92px; height:92px; border-radius:14px; border:1px solid var(--line);
            overflow:hidden; flex:0 0 auto; background:#fff;
        }
        .pic img{width:100%; height:100%; object-fit:cover; display:block;}
        .meta{flex:1 1 auto; min-width:0;}
        .name{margin:0; font-size:20px; font-weight:800;}
        .desc{margin:6px 0 0; color:var(--muted); font-size:14px; line-height:1.6;}

        .status-pill{
            display:inline-block; margin-top:10px; padding:4px 10px;
            border-radius:999px; border:1px solid var(--line); font-size:12px;
        }
        .status-pill.ok{color:var(--ok); background:#f2fff6; border-color:#c9f0d6;}
        .status-pill.pending{color:var(--pending); background:#fffaf0; border-color:#ffe3b5;}

        .grid{display:grid; grid-template-columns:1fr 1fr; gap:10px; margin-top:16px;}
        .item{border:1px solid #eee; border-radius:10px; padding:12px; background:#fafafa;}
        .k{font-size:12px; color:var(--muted); margin-bottom:6px;}
        .v{font-size:16px; font-weight:700; word-break:break-all;}

        .actions{margin-top:16px; display:flex; gap:10px; flex-wrap:wrap;}
        .btn{
            appearance:none; border:1px solid var(--line); background:#fff;
            padding:10px 14px; border-radius:12px; cursor:pointer; font-weight:700;
            text-decoration:none; color:#111; font:inherit; line-height:1.2;
        }
        .btn.home{margin-left:auto;}

        @media (max-width:620px){ .hero{align-items:flex-start;} .grid{grid-template-columns:1fr;} .btn.home{margin-left:0;} }
    </style>
</head>
<body>
<div class="topbar">
    <div class="inner">
        <div class="brand">业务端 · 订单详情</div>
        <div class="nav">
            <a href="/vip/order/list">订单列表</a>
            <a href="/vip/order/toPay">去下单</a>
            <a href="/">首页</a>
        </div>
    </div>
</div>

<div class="wrap">
    <div class="card">
        <div class="hero">
            <div class="pic">
                <img src="/static/image/OIP.jpg" alt="VIP商品图">
            </div>
            <div class="meta">
                <h1 class="name">618超值会员卡</h1>
                <p class="desc">这是业务端订单详情页，仅展示业务域视角信息，不直接展示支付中心内部字段。</p>
                <span class="status-pill ${((bizStatus == '已支付')?string('ok','pending'))}">业务状态：${bizStatus}</span>
            </div>
        </div>

        <div class="grid">
            <div class="item">
                <div class="k">业务单ID</div>
                <div class="v">${vipOrder.id}</div>
            </div>
            <div class="item">
                <div class="k">业务金额</div>
                <div class="v">¥ ${vipOrder.amount}</div>
            </div>
            <div class="item">
                <div class="k">业务创建时间</div>
                <div class="v">${(vipOrder.addTime?string('yyyy-MM-dd HH:mm:ss'))!'-'}</div>
            </div>
            <div class="item">
                <div class="k">业务更新时间</div>
                <div class="v">${(vipOrder.updateTime?string('yyyy-MM-dd HH:mm:ss'))!'-'}</div>
            </div>
            <div class="item">
                <div class="k">支付单ID(pay_order)</div>
                <div class="v">${payOrderId!0}</div>
            </div>
            <div class="item">
                <div class="k">支付单状态ID</div>
                <div class="v" id="payOrderStatusIdText">${payOrderStatusId!'-'}</div>
            </div>
        </div>

        <input type="hidden" id="payOrderId" value="${payOrderId!0}">
        <input type="hidden" id="bizOrderId" value="${vipOrder.id!0}">

        <div class="actions">
            <a class="btn" href="/vip/order/list">返回订单列表</a>
            <#if canContinuePay?? && canContinuePay>
                <button class="btn" type="button" onclick="retryPay(${vipOrder.id})">继续支付</button>
                <button class="btn" type="button" id="detailQueryBtn" onclick="queryPayStatus()">查询支付状态</button>
            <#else>
                <a class="btn" href="/vip/order/toPay">再买一单</a>
            </#if>
            <a class="btn home" href="/">返回首页</a>
        </div>
    </div>
</div>
<script src="https://apps.bdimg.com/libs/jquery/2.1.4/jquery.min.js"></script>
<script>
    function retryPay(bizOrderId) {
        $.post('/vip/order/ajax/retryPay', {bizOrderId: bizOrderId}, function (resp) {
            if (resp && resp.success) {
                window.location.href = resp.data;
                return;
            }
            alert(resp && resp.msg ? resp.msg : '继续支付失败');
        });
    }

    function queryPayStatus() {
        var btn = $('#detailQueryBtn');
        var bizOrderId = Number($('#bizOrderId').val() || 0);
        if (!bizOrderId) {
            alert('支付单不存在，无法查询');
            return;
        }
        btn.prop('disabled', true).text('查询中...');
        $.post('/vip/order/ajax/queryPayStatus', {bizOrderId: bizOrderId}, function (resp) {
            if (!resp || !resp.success) {
                alert(resp && resp.msg ? resp.msg : '查询失败');
                return;
            }
            var data = resp.data || {};
            if (typeof data.payOrderStatus !== 'undefined') {
                $('#payOrderStatusIdText').text(data.payOrderStatus);
            }
            if (data.bizStatus === 1 || data.payOrderStatus === 1) {
                alert('查询到支付成功，页面将刷新');
                location.reload();
                return;
            }
            alert(data.message || '状态已更新，请稍后刷新');
        }).fail(function () {
            alert('查询异常，请稍后重试');
        }).always(function () {
            btn.prop('disabled', false).text('查询支付状态');
        });
    }
</script>
</body>
</html>
