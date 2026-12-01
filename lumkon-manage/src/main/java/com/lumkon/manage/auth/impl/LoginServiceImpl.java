package com.lumkon.manage.auth.impl;

import com.lumkon.common.bean.base.BaseAssert;
import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.bean.sys.entity.User;
import com.lumkon.common.bean.sys.entity.UserProfile;
import com.lumkon.common.bean.sys.query.DepartmentQuery;
import com.lumkon.common.bean.sys.query.TenantQuery;
import com.lumkon.common.bean.sys.query.TenantUserQuery;
import com.lumkon.common.bean.sys.result.DepartmentResult;
import com.lumkon.common.bean.sys.result.TenantResult;
import com.lumkon.common.bean.sys.result.TenantUserResult;
import com.lumkon.common.bean.sys.vo.MessageVO;
import com.lumkon.common.bean.sys.entity.ValidateCode;
import com.lumkon.common.bean.sys.vo.UserVO;
import com.lumkon.common.enums.*;
import com.lumkon.common.utils.*;
import com.lumkon.common.enums.AuditEventEnum;
import com.lumkon.common.utils.TraceLogUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.config.aspectj.annotation.AuditEvent;
import com.lumkon.config.aspectj.annotation.LogPrint;
import com.lumkon.config.rabbitmq.MqProducer;
import com.lumkon.config.wecom.response.WeComUserRes;
import com.lumkon.config.wechat.response.WeChatSessionRes;
import com.lumkon.common.constant.ObjectCacheKey;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.sys.query.UserQuery;
import com.lumkon.common.bean.sys.result.UserResult;
import com.lumkon.common.bean.sys.vo.LoginVO;
import com.lumkon.common.bean.sys.vo.RouterVO;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.dao.sys.*;
import com.lumkon.manage.auth.ILoginService;
import com.lumkon.config.redis.RedisService;
import com.lumkon.manage.auth.ILoginValidateService;
import com.lumkon.manage.auth.IEncryptKeyService;
import com.lumkon.manage.auth.IOnlineSessionService;
import com.lumkon.config.wecom.WeComUtil;
import com.lumkon.config.wechat.WeChatUtil;
import com.lumkon.manage.sys.ITenantConfigService;
import com.lumkon.manage.sys.IPermissionService;
import com.lumkon.manage.sys.IUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/3/5 13:37
 */
@LogPrint
@Service
public class LoginServiceImpl implements ILoginService {
    private final static Logger logger = LoggerFactory.getLogger(LoginServiceImpl.class);
    @Autowired
    private UserDao userDao;
    @Autowired
    private RedisService redisService;
    @Autowired
    private ILoginValidateService loginValidateService;
    @Autowired
    private IEncryptKeyService encryptKeyService;
    @Autowired
    private MqProducer mqProducer;
    @Autowired
    private DepartmentDao departmentDao;
    @Autowired
    private WeComUtil weComUtil;
    @Autowired
    private UserProfileDao userProfileDao;
    @Autowired
    private WeChatUtil weChatUtil;
    @Autowired
    private TenantUserDao tenantUserDao;
    @Autowired
    private TenantDao tenantDao;
    @Autowired
    private IUserService userService;
    @Autowired
    private ITenantConfigService tenantConfigService;
    @Autowired
    private IPermissionService permissionService;
    @Autowired
    private IOnlineSessionService onlineSessionService;

    /**
     * 登录
     * @param loginVO 登录参数
     * @return 登录结果
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.LOGIN_SUCCESS, onlySuccess = true)
    public ResultData<Session> login(LoginVO loginVO) {
        ResultData<Session> result = new ResultData<>();
        try {
            result = this.executeLogin(loginVO);
            return result;
        } catch (BaseException exception) {
            Integer code = exception.getCode();
            int resultCode = code == null ? ErrorCodeEnum.SYSTEM_ERROR.getValue() : code;
            String message = exception.getMessage();
            result.setCode(resultCode);
            result.setMessage(message);
            throw exception;
        } catch (RuntimeException exception) {
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
            throw exception;
        }
    }

    /**
     * 登出
     * @return 登出结果
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.LOGOUT)
    public ResultData<Void> logout() {
        ResultData<Void> result = new ResultData<>();
        String sessionId = SessionHolder.getCurrentSessionId();
        try {
            if (StringUtil.isBlank(sessionId)) {
                result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
                return result;
            }
            String sessionIdKey = ObjectCacheKey.LOGIN_SESSION + sessionId;
            boolean deleted = redisService.del(sessionIdKey);
            if (!deleted) {
                result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
                return result;
            }
            Long tenantId = SessionHolder.getCurrentTenantId();
            ResultData<Void> untrackResult = onlineSessionService.untrack(tenantId, sessionId);
            boolean untracked = untrackResult.getCode() == ResultData.OK;
            if (!untracked) {
                logger.error("logout session index remove failed, tenantId={}", tenantId);
            }
            result.setCode(ResultData.OK);
            return result;
        } catch (BaseException exception) {
            Integer code = exception.getCode();
            int resultCode = code == null ? ErrorCodeEnum.SYSTEM_ERROR.getValue() : code;
            result.setCode(resultCode);
            result.setMessage(exception.getMessage());
            throw exception;
        } catch (RuntimeException exception) {
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
            throw exception;
        }
    }

    /**
     * 强制退出
     * @param loginVO 退出的参数
     * @return 退出结果
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.FORCE_LOGOUT)
    public ResultData<Void> forceLogout(LoginVO loginVO) {
        ResultData<Void> result = new ResultData<>();
        String sessionId = loginVO == null ? null : loginVO.getSessionId();
        Session targetSession = null;
        try {
            if (StringUtil.isBlank(sessionId)) {
                result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
                return result;
            }
            String sessionIdKey = ObjectCacheKey.LOGIN_SESSION + sessionId;
            String sessionJson = redisService.getValue(sessionIdKey);
            if (StringUtil.isBlank(sessionJson)) {
                result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
                return result;
            }
            targetSession = JsonUtil.toObject(sessionJson, Session.class);
            if (targetSession == null) {
                result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
                return result;
            }
            if (!SessionHolder.isSysAdmin()) {
                Long currentTenantId = SessionHolder.getCurrentTenantId();
                Long sessionTenantId = targetSession.getTenantId();
                if (!Objects.equals(currentTenantId, sessionTenantId)) {
                    result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
                    return result;
                }
            }
            boolean deleted = redisService.del(sessionIdKey);
            if (!deleted) {
                result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
                return result;
            }
            Long targetTenantId = targetSession.getTenantId();
            ResultData<Void> untrackResult = onlineSessionService.untrack(targetTenantId, sessionId);
            boolean untracked = untrackResult.getCode() == ResultData.OK;
            if (!untracked) {
                logger.error("force logout session index remove failed, tenantId={}", targetTenantId);
            }
            result.setCode(ResultData.OK);
            return result;
        } catch (BaseException exception) {
            Integer code = exception.getCode();
            int resultCode = code == null ? ErrorCodeEnum.SYSTEM_ERROR.getValue() : code;
            result.setCode(resultCode);
            result.setMessage(exception.getMessage());
            throw exception;
        } catch (RuntimeException exception) {
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
            throw exception;
        }
    }

    /**
     * 查询当前登录会话信息，含权限串集合与动态路由
     * @return 用户会话信息
     */
    @Override
    public ResultData<UserResult> queryLoginSession() {
        ResultData<UserResult> result = new ResultData<>();
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            result.setErrorCode(ErrorCodeEnum.NOT_LOGIN);
            return result;
        }
        UserQuery query = new UserQuery();
        query.setId(userId);
        ResultData<UserResult> detailResult = userService.queryUserDetail(query);
        if (detailResult.getCode() != ResultData.OK) {
            return detailResult;
        }
        UserResult userResult = detailResult.getData();
        Set<String> permissions = SessionHolder.getCurrentPermissions();
        userResult.setPermissions(permissions);
        ResultData<List<RouterVO>> routerResult = permissionService.buildRouters();
        List<RouterVO> routers = routerResult.getData();
        userResult.setRouters(routers);
        result.setData(userResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 执行登录校验并创建会话
     * @param loginVO 登录参数
     * @return 会话结果
     */
    private ResultData<Session> executeLogin(LoginVO loginVO) {
        ResultData<Session> result = new ResultData<>();
        ResultData<Void> checkResult = this.checkLoginTypeParam(loginVO);
        if (checkResult.getCode() != ResultData.OK) {
            result.setCode(checkResult.getCode());
            result.setMessage(checkResult.getMessage());
            return result;
        }
        ResultData<UserResult> validateLoginTypeResult = this.validateLoginType(loginVO);
        if (validateLoginTypeResult.getCode() != ResultData.OK) {
            result.setCode(validateLoginTypeResult.getCode());
            result.setMessage(validateLoginTypeResult.getMessage());
            return result;
        }
        UserResult userResult = validateLoginTypeResult.getData();
        Long userId = userResult.getId();
        String userName = userResult.getName();
        Long currentTenantId = userResult.getCurrentTenantId();
        loginVO.setUserId(userId);
        loginVO.setUserName(userName);
        loginVO.setTenantId(currentTenantId);
        if (!StatusEnum.NORMAL.getValue().equals(userResult.getStatus())) {
            result.setErrorCode(ErrorCodeEnum.USER_DISABLED);
            return result;
        }
        ResultData<Void> validateUserTenantData = this.validateUserTenant(userResult);
        if (validateUserTenantData.getCode() != ResultData.OK) {
            result.setCode(validateUserTenantData.getCode());
            result.setMessage(validateUserTenantData.getMessage());
            return result;
        }
        currentTenantId = userResult.getCurrentTenantId();
        loginVO.setTenantId(currentTenantId);
        Session session = new Session();
        Integer loginPlatform = loginVO.getLoginPlatform();
        boolean cached = this.cacheUserLoginInfo(userResult, session, loginPlatform);
        if (!cached) {
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
            return result;
        }
        String sessionId = session.getSessionId();
        loginVO.setSessionId(sessionId);
        // 建立登录上下文供审计切面补全操作人，由切面采集后清理
        SessionHolder.initLocalSession(session);
        try {
            TraceLogUtil.cacheTrackUserId(userId);
            TraceLogUtil.cacheTenantId(currentTenantId);
            LoginPlatformEnum platformEnum = LoginPlatformEnum.indexOf(loginPlatform);
            String platformDesc = platformEnum.getDesc();
            TraceLogUtil.cacheLoginPlatform(platformDesc);
            this.sendLoginMessageSafely(userResult);
        } finally {
            TraceLogUtil.removeUserId();
            TraceLogUtil.removeTenantId();
            TraceLogUtil.removeLoginPlatform();
        }
        result.setData(session);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 检查登录类型参数
     * @param loginVO 登录参数
     * @return 检查结果
     *
     * Predicate<LoginVO> predicate 是一个函数式接口，用于对 LoginVO 对象进行条件判断，返回布尔值。
     */
    private ResultData<Void> checkLoginTypeParam(LoginVO loginVO) {
        ResultData<Void> result = new ResultData<>();
        if (loginVO == null || loginVO.getLoginType() == null || loginVO.getLoginPlatform() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Predicate<LoginVO> checkPredicate = vo -> false;
        if (LoginTypeEnum.PASSWORD.getValue().equals(loginVO.getLoginType())) {
            checkPredicate = vo ->
                    StringUtil.isBlank(loginVO.getLoginName())
                            || StringUtil.isBlank(loginVO.getPassword())
                            || StringUtil.isBlank(loginVO.getValidateId())
                            || StringUtil.isBlank(loginVO.getValidateValue());
        } else if (LoginTypeEnum.MESSAGE.getValue().equals(loginVO.getLoginType())) {
            checkPredicate = vo ->
                    StringUtil.isBlank(loginVO.getPhone())
                            || StringUtil.isBlank(loginVO.getValidateId())
                            || StringUtil.isBlank(loginVO.getValidateValue());
        } else if (LoginTypeEnum.EMAIL.getValue().equals(loginVO.getLoginType())) {
            checkPredicate = vo ->
                    StringUtil.isBlank(loginVO.getEmail())
                            || StringUtil.isBlank(loginVO.getValidateId())
                            || StringUtil.isBlank(loginVO.getValidateValue());
        } else if (LoginTypeEnum.WECOM_OAUTH.getValue().equals(loginVO.getLoginType())) {
            checkPredicate = vo ->
                    StringUtil.isBlank(loginVO.getLoginName())
                            || loginVO.getTenantId() == null ;
        } else if (LoginTypeEnum.WECHAT.getValue().equals(loginVO.getLoginType())) {
            checkPredicate = vo ->
                    StringUtil.isBlank(loginVO.getWxCode());
        }
        boolean bo = checkPredicate.test(loginVO);
        if (bo) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 验证登录类型
     * @param loginVO 登录参数
     * @return 登录验证结果
     */
    private ResultData<UserResult> validateLoginType(LoginVO loginVO) {
        ResultData<UserResult> result = new ResultData<>();
        UserResult userResult = null;
        Integer loginType = loginVO.getLoginType();
        // 校验验证码
        ValidateCode code = new ValidateCode();
        code.setUuid(loginVO.getValidateId());
        code.setValue(loginVO.getValidateValue());
        code.setLoginType(loginType);
        ResultData<Void> validateResult = loginValidateService.checkValidateCode(code);
        BaseAssert.assertTrue(validateResult);
        // 处理不同登录类型
        if (LoginTypeEnum.PASSWORD.getValue().equals(loginType)) {
            UserQuery userQuery = new UserQuery();
            userQuery.setLoginName(loginVO.getLoginName());
            userResult = userDao.queryUser(userQuery);
            if (userResult == null) {
                result.setErrorCode(ErrorCodeEnum.LONG_NAME_NOT_EXIST);
                return result;
            }
            // 一次性消费密钥ID对应的密钥
            String desKey = encryptKeyService.consumeEncryptKey(loginVO.getKeyId());
            if (StringUtil.isBlank(desKey)) {
                result.setErrorCode(ErrorCodeEnum.ENCRYPT_KEY_INVALID);
                return result;
            }
            String password = DecryptUtil.des(loginVO.getPassword(), desKey);
            if (StringUtil.isBlank(password)) {
                result.setErrorCode(ErrorCodeEnum.ENCRYPT_KEY_INVALID);
                return result;
            }
            String pwd1 = userResult.getPassword();
            String pwd2 = EncryptUtil.md5(password);
            if (!pwd1.equals(pwd2)) {
                result.setErrorCode(ErrorCodeEnum.LONG_PASSWORD_ERROR);
                return result;
            }
        } else if (LoginTypeEnum.MESSAGE.getValue().equals(loginType)) {
            UserQuery userQuery = new UserQuery();
            userQuery.setPhone(loginVO.getPhone());
            userResult = userDao.queryUser(userQuery);
            if (userResult == null) {
                result.setErrorCode(ErrorCodeEnum.PHONE_NOT_EXIST);
                return result;
            }
        }  else if (LoginTypeEnum.EMAIL.getValue().equals(loginType)) {
            UserQuery userQuery = new UserQuery();
            userQuery.setEmail(loginVO.getEmail());
            userResult = userDao.queryUser(userQuery);
            if (userResult == null) {
                result.setErrorCode(ErrorCodeEnum.EMAIL_NOT_EXIST);
                return result;
            }
        } else if (LoginTypeEnum.WECOM_OAUTH.getValue().equals(loginType)) {
            ResultData<Map<String, String>> mapResult = tenantConfigService.queryTenantConfigMap(loginVO.getTenantId());
            Map<String, String> configMap = mapResult.getData();
            String corpId = configMap.get(TenantConfigEnum.WECOM_CORP_ID.getKey());
            String corpSecret = configMap.get(TenantConfigEnum.WECOM_CORP_SECRET.getKey());
            WeComUserRes userInfo = weComUtil.getUserInfo(loginVO.getLoginName(), corpId, corpSecret);
            if (userInfo == null || StringUtil.isBlank(userInfo.getUserid())) {
                result.setErrorCode(ErrorCodeEnum.WECOM_LOGIN_FAIL);
                return result;
            }
            UserProfile userProfile = userProfileDao.queryByWecomId(userInfo.getUserid());
            if (userProfile == null) {
                result.setErrorCode(ErrorCodeEnum.WECOM_NOT_BIND_USER);
                return result;
            }
            UserQuery userQuery = new UserQuery();
            userQuery.setId(userProfile.getId());
            userResult = userDao.queryUser(userQuery);
            if (userResult == null) {
                result.setErrorCode(ErrorCodeEnum.EMAIL_NOT_EXIST);
                return result;
            }
        } else if (LoginTypeEnum.WECHAT.getValue().equals(loginType)) {
            WeChatSessionRes weChatSessionRes = weChatUtil.code2Session(loginVO.getWxCode());
            if (weChatSessionRes == null || StringUtil.isBlank(weChatSessionRes.getOpenid())) {
                result.setErrorCode(ErrorCodeEnum.WECHAT_LOGIN_FAIL);
                return result;
            }
            UserProfile wxProfile = userProfileDao.queryByWxOpenId(weChatSessionRes.getOpenid());
            if (wxProfile != null) {
                UserQuery wxUserQuery = new UserQuery();
                wxUserQuery.setId(wxProfile.getId());
                userResult = userDao.queryUser(wxUserQuery);
            }
            if (userResult == null) {
                // 未绑定则自动创建默认账号
                userResult = this.createWeChatDefaultUser(weChatSessionRes);
                if (userResult == null) {
                    result.setErrorCode(ErrorCodeEnum.WECHAT_LOGIN_FAIL);
                    return result;
                }
            }
        } else {
            result.setErrorCode(ErrorCodeEnum.LOGIN_TYPE_UNKNOWN);
            return result;
        }
        result.setData(userResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 验证用户租户
     * @param userResult
     * @return
     */
    private ResultData<Void> validateUserTenant(UserResult userResult) {
        ResultData<Void> result = new ResultData<>();
        if (Objects.equals(AccountTypeEnum.indexOf(userResult.getAccountType()).getValue(), AccountTypeEnum.SITE_ADMIN.getValue())) {
            result.setCode(ResultData.OK);
            return result;
        }
        Long userId = userResult.getId();
        TenantUserQuery tenantUserQuery = new TenantUserQuery();
        tenantUserQuery.setUserId(userId);
        tenantUserQuery.setPage(false);
        List<TenantUserResult> tenantUserList = tenantUserDao.queryTenantUserList(tenantUserQuery);
        if (CollectionUtil.isEmpty(tenantUserList)) {
            result.setErrorCode(ErrorCodeEnum.USER_NOT_JOIN_NORMAL_TENANT);
            return result;
        }
        List<Long> tenantIds = tenantUserList.stream().map(TenantUserResult::getTenantId).distinct().toList();
        TenantQuery tenantQuery = new TenantQuery();
        tenantQuery.setIds(tenantIds);
        tenantQuery.setStatus(StatusEnum.NORMAL.getValue());
        tenantQuery.setPage(false);
        List<TenantResult> tenantList = tenantDao.queryTenantList(tenantQuery);
        if (CollectionUtil.isEmpty(tenantList)) {
            result.setErrorCode(ErrorCodeEnum.USER_NOT_JOIN_NORMAL_TENANT);
            return result;
        }
        List<Long> finalTenantIds = tenantList.stream().map(TenantResult::getId).distinct().toList();
        Map<Long, TenantUserResult> tenantUserMap = tenantUserList.stream().filter(v -> finalTenantIds.contains(v.getTenantId())).collect(Collectors.toMap(TenantUserResult::getTenantId, v -> v, (v1, v2) -> v2));
        TenantUserResult tenantUserResult = tenantUserMap.get(userResult.getCurrentTenantId());
        if (tenantUserResult == null) {
            tenantUserResult = tenantUserMap.get(finalTenantIds.get(0));
            // 更新用户的当前租户id
            User user = new User();
            user.setId(userId);
            user.setCurrentTenantId(tenantUserResult.getTenantId());
            userDao.updateDBById(user);
        }
        userResult.setRoleType(tenantUserResult.getRoleType());
        userResult.setDeptId(tenantUserResult.getDeptId());
        userResult.setCurrentTenantId(tenantUserResult.getTenantId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 缓存用户登录信息
     * @param userResult 用户信息
     * @param session 登录会话
     * @param loginPlatform 登录平台
     * @return  缓存结果
     */
    private boolean cacheUserLoginInfo(UserResult userResult, Session session, Integer loginPlatform) {
        String sessionId = UUID.randomUUID().toString().replaceAll("-","");
        session.setSessionId(sessionId);
        Long tenantId = userResult.getCurrentTenantId();
        session.setTenantId(tenantId);
        session.setUserId(userResult.getId());
        session.setDeptId(userResult.getDeptId());
        session.setAccountType(userResult.getAccountType());
        session.setLoginPlatform(loginPlatform);
        session.setRoleType(userResult.getRoleType());
        permissionService.loadPermission(session);
        DepartmentQuery departmentQuery = new DepartmentQuery();
        departmentQuery.setTenantId(tenantId);
        departmentQuery.setId(userResult.getDeptId());
        DepartmentResult department = departmentDao.queryDepartment(departmentQuery);
        if (department != null) {
            departmentQuery.setId(null);
            departmentQuery.setCode(department.getCode());
            List<DepartmentResult> departmentList = departmentDao.queryDepartmentList(departmentQuery);
            session.setDeptIds(StringUtil.join(departmentList.stream().map(DepartmentResult::getId).toList(), ","));
        }
        String sessionIdKey = ObjectCacheKey.LOGIN_SESSION + sessionId;
        long loginTime = System.currentTimeMillis();
        session.setLoginTime(loginTime);
        String sessionJson = JsonUtil.toString(session);
        boolean cached = redisService.setStr(sessionIdKey, sessionJson, 60 * 60);
        if (!cached) {
            return false;
        }
        ResultData<Void> trackResult = onlineSessionService.track(session);
        boolean tracked = trackResult.getCode() == ResultData.OK;
        if (!tracked) {
            logger.error("login session index update failed, tenantId={}", tenantId);
        }
        return true;
    }

    /**
     * 发送登录消息，异常仅记录日志不影响登录
     * @param userResult 登录用户
     */
    private void sendLoginMessageSafely(UserResult userResult) {
        try {
            this.sendLoginMessage(userResult);
        } catch (RuntimeException exception) {
            String errorMessage = exception.getMessage();
            logger.error("login message publish failed, errMsg={}", errorMessage, exception);
        }
    }

    /**
     * 发送登录消息
     * @param userResult 登录参数
     */
    private void sendLoginMessage(UserResult userResult) {
        MessageVO messageVO = new MessageVO();
        messageVO.setType(MessageTypeEnum.LOGIN.getType());
        messageVO.setTitle(MessageTypeEnum.LOGIN.getTitle());
        String content = MessageTypeEnum.LOGIN.getContent();
        messageVO.setContent(String.format(content, userResult.getName(), DateUtil.getCurrentTime(DateUtil.YYYYMMDD_HHMMSS)));
        messageVO.setUserIds(List.of(userResult.getId()));
        messageVO.setRefId(userResult.getId());
        messageVO.setTenantId(userResult.getCurrentTenantId());
        mqProducer.sendSystemMessageMq(JsonUtil.toString(messageVO));
    }

    /**
     * 创建微信默认账号
     * @param wxSession 微信登录会话
     * @return 用户信息
     */
    private UserResult createWeChatDefaultUser(WeChatSessionRes wxSession) {
        if (wxSession == null || StringUtil.isBlank(wxSession.getOpenid())) {
            logger.warn("invalid wxSession");
            return null;
        }
        String openid = wxSession.getOpenid();
        UserProfile existProfile = userProfileDao.queryByWxOpenId(openid);
        if (existProfile != null) {
            UserQuery userQuery = new UserQuery();
            userQuery.setId(existProfile.getId());
            return userDao.queryUser(userQuery);
        }
        try {
            // 系统代建首登账号，以默认租户组织管理员身份执行
            SessionHolder.setCurrentUserId(201L);
            SessionHolder.setCurrentTenantId(103L);
            SessionHolder.setCurrentRoleType(RoleTypeEnum.ORG_ADMIN.getValue());
            UserVO userVO = new UserVO();
            userVO.setLoginName("wx_" + openid);
            String tail = openid.length() > 4 ? openid.substring(openid.length() - 4) : openid;
            userVO.setName("微信用户" + tail);
            userVO.setWxOpenId(openid);
            userVO.setWxUnionId(wxSession.getUnionid());
            ResultData<Long> result = userService.createUser(userVO);
            BaseAssert.assertTrue(result);
            UserQuery userQuery = new UserQuery();
            userQuery.setId(result.getData());
            return userDao.queryUser(userQuery);
        } catch (Exception e) {
            logger.error("createWxDefaultUser error", e);
        } finally {
            SessionHolder.clearLocalSession();
        }
        return null;
    }
}
