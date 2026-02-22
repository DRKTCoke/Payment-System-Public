<!doctype html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8"/>
    <meta name="viewport" content="width=device-width,initial-scale=1"/>
    <title>模拟业务端订单查询</title>
    <style>
        body { font-family: -apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,"PingFang SC","Microsoft YaHei",sans-serif; margin:0; background:#f6f7fb; color:#111; }
        .wrap { max-width: 1000px; margin: 24px auto; padding: 0 16px; }
        .card { background:#fff; border:1px solid #e9e9ee; border-radius:12px; padding:16px; }
        .head { display:flex; justify-content:space-between; align-items:center; margin-bottom:14px; }
        .title { font-size:20px; font-weight:700; }
        .actions a { margin-left:8px; text-decoration:none; color:#111; border:1px solid #ddd; padding:8px 12px; border-radius:8px; }
        table { width:100%; border-collapse: collapse; }
        th, td { border-bottom:1px solid #f0f0f0; padding:10px 8px; text-align:left; font-size:14px; }
        th { background:#fafafa; }
        .ok { color:#16794c; font-weight:600; }
        .pending { color:#9a5b00; font-weight:600; }
        .empty { color:#667085; padding:16px 4px; }
    </style>
</head>
<body>
<div class="wrap">
    <div class="card">
        <div class="head">
            <div class="title">模拟业务端订单查询（VIP）</div>
            <div class="actions">
                <a href="/vip/order/toPay">去下单</a>
                <a href="/">首页</a>
            </div>
        </div>

        <table>
            <thead>
            <tr>
                <th>业务单ID(vip_order)</th>
                <th>业务金额</th>
                <th>业务状态</th>
                <th>支付单ID(pay_order)</th>
                <th>支付状态</th>
                <th>创建时间</th>
            </tr>
            </thead>
            <tbody>
            <#if rows?? && (rows?size > 0)>
                <#list rows as row>
                    <tr>
                        <td>${row["vipOrder"].id}</td>
                        <td>¥ ${row["vipOrder"].amount}</td>
                        <td>
                            <span class="${(row["bizStatus"] == '已支付')?string('ok','pending')}">${row["bizStatus"]}</span>
                        </td>
                        <td><#if row["payOrder"]??>${row["payOrder"].id}<#else>-</#if></td>
                        <td>
                            <span class="${(row["payStatus"] == '已支付')?string('ok','pending')}">${row["payStatus"]}</span>
                        </td>
                        <td>${(row["vipOrder"].addTime?string('yyyy-MM-dd HH:mm:ss'))!'-'}</td>
                    </tr>
                </#list>
            <#else>
                <tr>
                    <td colspan="6" class="empty">暂无订单，先去购买一个 VIP 订单试试。</td>
                </tr>
            </#if>
            </tbody>
        </table>
    </div>
</div>
</body>
</html>
