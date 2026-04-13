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
        .closed { color:#8a4baf; font-weight:600; }
        .cancelled { color:#c2410c; font-weight:600; }
        .empty { color:#667085; padding:16px 4px; }
        .btn { border:1px solid #ddd; background:#fff; border-radius:8px; padding:6px 10px; cursor:pointer; margin-right:6px; }
        .btn:hover { background:#f7f7f7; }
        .hint { display:block; margin-top:4px; font-size:12px; color:#b54708; }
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
                <th>创建时间</th>
                <th>操作</th>
                <th>详情</th>
            </tr>
            </thead>
            <tbody>
            <#if rows?? && (rows?size > 0)>
                <#list rows as row>
                    <tr>
                        <td>${row["vipOrder"].id}</td>
                        <td>¥ ${row["vipOrder"].amount}</td>
                        <td>
                            <#if row["bizStatus"] == '已支付'>
                                <span class="ok">${row["bizStatus"]}</span>
                            <#elseif row["bizStatus"] == '已关闭'>
                                <span class="closed">${row["bizStatus"]}</span>
                            <#elseif row["bizStatus"] == '已取消'>
                                <span class="cancelled">${row["bizStatus"]}</span>
                            <#else>
                                <span class="pending">${row["bizStatus"]}</span>
                            </#if>
                        </td>
                        <td>${(row["vipOrder"].addTime?string('yyyy-MM-dd HH:mm:ss'))!'-'}</td>
                        <td>
                            <#if row["canContinuePay"]>
                                <button class="btn" type="button" onclick="retryPay(${row["vipOrder"].id})">继续支付</button>
                            <#elseif row["bizStatus"] == '已关闭'>
                                <span class="closed">已关闭</span>
                            <#elseif row["bizStatus"] == '已取消'>
                                <span class="cancelled">已取消</span>
                            </#if>

                            <#if row["canRefund"]>
                                <button class="btn" type="button" onclick="refundOrder(${row["vipOrder"].id})">退款（占位）</button>
                            <#elseif !row["canContinuePay"] && row["bizStatus"] != '已关闭' && row["bizStatus"] != '已取消'>
                                -
                            </#if>

                            <#if row["paymentHint"]?? && row["paymentHint"]?length gt 0>
                                <span class="hint">${row["paymentHint"]}</span>
                            </#if>
                        </td>
                        <td>
                            <a class="btn" href="/vip/order/detail/${row["vipOrder"].id}" style="display:inline-block;text-decoration:none;color:#111;">详情</a>
                        </td>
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

    function refundOrder(bizOrderId) {
        $.post('/vip/order/ajax/refund', {bizOrderId: bizOrderId}, function (resp) {
            alert(resp && resp.msg ? resp.msg : '退款请求失败');
        });
    }
</script>
</body>
</html>
