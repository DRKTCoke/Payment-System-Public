<!doctype html>
<html lang="zh-CN">
<head>
    <meta charset="utf-8" />
    <meta name="viewport" content="width=device-width,initial-scale=1" />
    <title>支付结果</title>
    <style>
        :root { --bg:#f6f7fb; --card:#fff; --text:#111; --muted:#666; --line:#e9e9ee; }
        body { margin:0; font-family: -apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,Helvetica,Arial,"PingFang SC","Microsoft YaHei",sans-serif; background:var(--bg); color:var(--text); }
        .wrap { max-width: 720px; margin: 32px auto; padding: 0 16px; }
        .card { background:var(--card); border:1px solid var(--line); border-radius:14px; padding:20px; box-shadow: 0 6px 24px rgba(0,0,0,.06); }
        .title { display:flex; align-items:center; gap:10px; margin:0 0 14px; }
        .badge { font-size: 12px; padding: 4px 10px; border-radius: 999px; border: 1px solid var(--line); color: var(--muted); }
        .grid { display:grid; grid-template-columns: 1fr 1fr; gap:12px; margin-top:12px; }
        .item { border:1px solid var(--line); border-radius:12px; padding:12px; }
        .k { font-size: 12px; color: var(--muted); margin-bottom:6px; }
        .v { font-size: 16px; font-weight: 600; word-break: break-all; }
        .hint { margin-top:14px; padding:12px; border-radius:12px; border:1px solid var(--line); background: #fafbff; }
        .hint strong { display:block; margin-bottom:6px; }
        .actions { display:flex; flex-wrap:wrap; gap:10px; margin-top:14px; }
        .btn { appearance:none; border:1px solid var(--line); background:#fff; padding:10px 14px; border-radius:12px; cursor:pointer; font-weight:600; }
        .btn.home { margin-left:auto; }
        .btn.primary { background:#111; color:#fff; border-color:#111; }
        .btn:active { transform: translateY(1px); }
        .footer { margin-top:14px; font-size:12px; color: var(--muted); display:flex; justify-content:space-between; gap:10px; }
        .mono { font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, "Liberation Mono", "Courier New", monospace; }
        .jump { margin-top: 12px; padding: 10px 12px; border-radius: 10px; border: 1px dashed #c9f0d6; background:#f2fff6; color:#16794c; }
        @media (max-width: 560px){ .grid { grid-template-columns: 1fr; } .footer { flex-direction: column; } .btn.home { margin-left:0; } }
    </style>
</head>
<body>
<div class="wrap">
    <div class="card">
        <div class="title">
            <h2 style="margin:0;">支付结果</h2>
            <span id="statusBadge" class="badge">状态：加载中</span>
        </div>

        <div class="grid">
            <div class="item">
                <div class="k">订单ID</div>
                <div class="v mono">${order.id!''}</div>
            </div>

            <div class="item">
                <div class="k">金额</div>
                <div class="v">¥ ${order.amount!''}</div>
            </div>

            <div class="item">
                <div class="k">当前状态（展示用）</div>
                <div class="v" id="statusText">${order.status!'—'}</div>
            </div>

            <div class="item">
                <div class="k">说明</div>
                <div class="v" id="statusDesc" style="font-weight:500;color:var(--muted);">—</div>
            </div>
        </div>

        <!-- 关键：不要让 freemarker 因为缺字段直接炸 -->
        <input type="hidden" id="orderStatusId" value="${order.status!0}">
        <input type="hidden" id="payOrderId" value="${order.id!0}">

        <div class="hint" id="hintBox">
            <strong id="hintTitle">提示</strong>
            <div id="hintBody" style="color:var(--muted); line-height:1.6;">
                如果这里显示“未支付/处理中”，通常是异步通知还没打到本地或你本地端口无法被外网访问。页面会自动刷新一会儿，你也可以手动刷新。
            </div>
        </div>

        <div class="actions">
            <button class="btn primary" onclick="location.reload()">手动刷新</button>
            <button class="btn" id="manualQueryBtn" onclick="manualQueryStatus()">查询最新状态</button>
            <#if (order.status!0) == 1>
                <#if bizDetailUrl??>
                    <button class="btn" onclick="location.href='${bizDetailUrl}'">订单详情</button>
                </#if>
            <#else>
                <button class="btn" onclick="location.href='/pay/order/${order.id!0}'">返回订单</button>
            </#if>
            <button class="btn home" onclick="location.href='/'">回首页</button>
        </div>

        <#if bizDetailUrl??>
            <div id="jumpBox" class="jump" style="display:none;">
                支付成功，<span id="jumpCountdown" class="mono">5</span> 秒后自动跳转到业务订单详情。
            </div>
        </#if>

        <div class="footer">
            <div>本页自动刷新：<span id="pollInfo">—</span></div>
            <div>时间：<span id="nowTime" class="mono"></span></div>
        </div>
    </div>
</div>

<script>
    (function () {
        var badge = document.getElementById("statusBadge");
        var desc  = document.getElementById("statusDesc");
        var title = document.getElementById("hintTitle");
        var body  = document.getElementById("hintBody");
        var poll  = document.getElementById("pollInfo");
        var now   = document.getElementById("nowTime");
        var jumpBox = document.getElementById("jumpBox");
        var jumpCountdown = document.getElementById("jumpCountdown");
        var bizDetailUrl = "${(bizDetailUrl!'')?js_string}";
        var manualQueryBtn = document.getElementById("manualQueryBtn");
        var payOrderId = Number(document.getElementById("payOrderId").value || 0);
        var querying = false;
        var timer = null;
        var autoRefreshStopped = false;

        window.manualQueryStatus = function () {
            if (querying) {
                return;
            }
            if (!payOrderId) {
                alert("订单号异常，无法查询");
                return;
            }
            querying = true;
            stopAutoRefresh();
            manualQueryBtn.textContent = "查询中...";
            manualQueryBtn.disabled = true;

            var requestBody = "orderId=" + encodeURIComponent(payOrderId);
            fetch("/pay/order/query-status", {
                method: "POST",
                headers: {"Content-Type": "application/x-www-form-urlencoded; charset=UTF-8"},
                body: requestBody
            }).then(function (resp) {
                return resp.json();
            }).then(function (resp) {
                if (!resp || !resp.success) {
                    alert(resp && resp.msg ? resp.msg : "查询失败");
                    return;
                }

                var data = resp.data || {};
                if (typeof data.localStatus === "number") {
                    document.getElementById("orderStatusId").value = String(data.localStatus);
                }
                if (data.localStatusName) {
                    document.getElementById("statusText").textContent = data.localStatusName;
                }
                if (data.message) {
                    document.getElementById("hintBody").textContent = data.message;
                }
                if (data.localStatus === 1) {
                    alert("查询到支付成功，页面将刷新。");
                    location.reload();
                    return;
                }
                alert(data.message || "已刷新最新状态");
            }).catch(function () {
                alert("查询异常，请稍后重试");
            }).finally(function () {
                querying = false;
                manualQueryBtn.textContent = "查询最新状态";
                manualQueryBtn.disabled = false;
            });
        };

        function stopAutoRefresh() {
            if (timer) {
                clearInterval(timer);
                timer = null;
            }
            autoRefreshStopped = true;
            poll.textContent = "手动查询中，已暂停自动刷新";
        }

        function setupBizJump() {
            if (!bizDetailUrl || !jumpBox || !jumpCountdown) {
                return;
            }
            jumpBox.style.display = "block";
            var left = 5;
            jumpCountdown.textContent = String(left);

            var timer = setInterval(function () {
                left--;
                if (left <= 0) {
                    clearInterval(timer);
                    location.href = bizDetailUrl;
                    return;
                }
                jumpCountdown.textContent = String(left);
            }, 1000);
        }

        function setUI(type, badgeText, descText, titleText, bodyText) {
            badge.textContent = badgeText;
            desc.textContent  = descText;
            title.textContent = titleText;
            body.textContent  = bodyText;

            if (type === "ok") {
                badge.style.cssText = "border-color:#c9f0d6;background:#f2fff6;color:#16794c;";
            } else if (type === "pending") {
                badge.style.cssText = "border-color:#ffe3b5;background:#fffaf0;color:#9a5b00;";
            } else {
                badge.style.cssText = "border-color:#ffd0d0;background:#fff5f5;color:#b42318;";
            }
        }

        // 时间显示
        function tick() {
            var d = new Date();
            now.textContent = d.toISOString().replace("T"," ").slice(0,19);
        }
        tick();
        setInterval(tick, 1000);

        // statusId 兜底：缺字段 / 空串 / NaN 都当 0（处理中）
        var statusIdRaw = document.getElementById("orderStatusId").value;
        var statusId = Number(statusIdRaw);
        if (!Number.isFinite(statusId)) statusId = 0;

        // ====== 按你的枚举：0未支付、1已支付、3已取消、4已关闭、5失败 ======
        if (statusId === 1) {
            manualQueryBtn.style.display = "none";
            setUI("ok", "状态：已支付", "支付成功", "支付完成", "支付已确认，可以安全离开本页面。");
            poll.textContent = "无需刷新";
            setupBizJump();
            return;
        }

        if (statusId === 3) {
            manualQueryBtn.style.display = "none";
            setUI("fail", "状态：已取消", "订单已取消", "已取消", "订单因超时被取消，如三方渠道回调晚到，系统会继续修正状态。");
            poll.textContent = "无需刷新";
            return;
        }

        if (statusId === 4) {
            manualQueryBtn.style.display = "none";
            setUI("fail", "状态：已关闭", "订单已关闭", "已关闭", "订单已关闭，当前不再继续支付。");
            poll.textContent = "无需刷新";
            return;
        }

        if (statusId === 5) {
            setUI("fail", "状态：支付失败", "支付失败", "支付失败", "支付未完成，可返回订单重新发起支付。");
            poll.textContent = "无需刷新";
            return;
        }

        // ====== 0 / 其他：处理中 ======
        setUI(
            "pending",
            "状态：处理中",
            "等待支付结果",
            "处理中",
            "如果你在本地环境测试，异步通知可能无法回调到本机（或被 ngrok/端口限制）。页面将自动刷新。"
        );

        // 自动刷新：最多 40 次，每 3 秒
        var maxTimes = 40;
        var interval = 3000;
        var times = 0;

        poll.textContent = times + "/" + maxTimes;

        timer = setInterval(function () {
            times++;
            poll.textContent = times + "/" + maxTimes;

            if (querying || autoRefreshStopped) {
                return;
            }

            if (times >= maxTimes) {
                clearInterval(timer);
                poll.textContent = "已停止自动刷新";
                setUI(
                    "pending",
                    "状态：仍在处理中",
                    "结果未同步",
                    "仍在处理中",
                    "自动刷新已停止。请检查：1）异步回调是否打到本地 2）notifyUrl 是否可达 3）回调日志/流水是否写入。"
                );
                return;
            }
            location.reload();
        }, interval);

    })();
</script>
</body>
</html>
