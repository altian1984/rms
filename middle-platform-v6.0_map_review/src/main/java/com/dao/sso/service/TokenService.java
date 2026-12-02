package com.dao.sso.service;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.dao.sso.entity.User;
import com.dao.sso.entity.UserType;
import org.springframework.stereotype.Service;


/**
 * @author wangrifeng
 * @date 2019-01-20 20:41
 */
@Service("TokenService")
public class TokenService {

    /**
     * 生成token
     *
     * @param user
     * @return
     */
    public String getToken(User user, String appId) {
        String token = "";
        String secret = user.getPassword();
        String keyId = String.valueOf(System.currentTimeMillis());
        if(user.getUserType() != null && user.getUserType().equals(UserType.APP)){
            keyId = "appToken";
        }
        token = JWT.create().withAudience(user.getId(), appId).withKeyId(keyId)// 将 user id 保存到 token 里面
                .sign(Algorithm.HMAC256(secret));// 以 password 作为 token 的密钥
        return token;
    }
}
