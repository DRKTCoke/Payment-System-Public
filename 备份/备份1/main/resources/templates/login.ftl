<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>登录</title>
    <script src="https://apps.bdimg.com/libs/jquery/2.1.4/jquery.min.js"></script>
</head>
<style>
    .login-box{
        margin: 100px 152px;
    }
    .name-line {
        height: 50px;
        line-height: 50px;
    }
    input{
        margin-left: 10px;
    }
    .button {
        margin-top: 40px;
        background: orange;
        width: 96px;
        text-align: center;
        border-radius: 10px;
        height: 30px;
        line-height: 30px;
        color: white;
        margin-left: 108px;
        cursor: pointer;
        user-select: none;
    }
</style>
<body>
<div>
    <input type="hidden" id="callback" value="${callback!''}">
    <div class="login-box">
        <div class="name-line">
            <span>姓名</span> <input class="name" id="userName" autocomplete="off">
        </div>
        <div class="name-line">
            <span>密码</span> <input class="password" id="password" type="password" autocomplete="off">
        </div>

        <div class="button">登录</div>
    </div>
</div>

<script>
    $(function(){
        $(".button").click(function(){
            var name = $("#userName").val().trim();
            var password = $("#password").val();

            if(name === '' || password === ''){
                alert('用户名和密码不能为空');
                return;
            }

            $.ajax({
                type: "post",
                url: "/u/login/verify",
                data: {"userName": name, "password": password},
                success: function(data){
                    if (data.success){
                        var call = $("#callback").val();
                        window.location.href = call ? call : '/'; // 默认跳主页
                    } else {
                        alert(data.msg || '登录失败');
                    }
                },
                error: function(){
                    alert('请求失败，请稍后重试');
                }
            });
        });

        // 回车键提交
        $("#userName, #password").keydown(function(e){
            if(e.key === "Enter"){
                $(".button").click();
            }
        });
    });
</script>
</body>
</html>

