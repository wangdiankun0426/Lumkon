package com.lumkon.manage.auth.impl;

import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.sys.entity.UserToken;
import com.lumkon.common.bean.sys.query.DepartmentQuery;
import com.lumkon.common.bean.sys.query.TenantQuery;
import com.lumkon.common.bean.sys.query.UserQuery;
import com.lumkon.common.bean.sys.query.UserTokenQuery;
import com.lumkon.common.bean.sys.result.DepartmentResult;
import com.lumkon.common.bean.sys.result.TenantResult;
import com.lumkon.common.bean.sys.result.UserResult;
import com.lumkon.common.bean.sys.result.UserTokenResult;
import com.lumkon.common.bean.sys.vo.UserTokenVO;
import com.lumkon.common.constant.ObjectCacheKey;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.dao.sys.DepartmentDao;
import com.lumkon.dao.sys.TenantDao;
import com.lumkon.dao.sys.UserDao;
import com.lumkon.dao.sys.UserTokenDao;
import com.lumkon.manage.BaseService;
import com.lumkon.manage.auth.IUserTokenService;
import com.lumkon.manage.sys.IPermissionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Timestamp;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-05 23:30:00
 * 用户访问令牌服务实现
 */
@Service
public class UserTokenServiceImpl extends BaseService<UserTokenQuery, UserTokenResult> implements IUserTokenService {
    private final static Logger logger = LoggerFactory.getLogger(UserTokenServiceImpl.class);
    /**
     * 默认有效天数
     */
    private final static int DEFAULT_EXPIRE_DAYS = 90;
    /**
     * 最长有效天数
     */
    private final static int MAX_EXPIRE_DAYS = 365;
    /**
     * 令牌展示前缀长度
     */
    private final static int PREFIX_LENGTH = 12;
    @Autowired
    private UserTokenDao userTokenDao;
    @Autowired
    private UserDao userDao;
    @Autowired
    private DepartmentDao departmentDao;
    @Autowired
    private TenantDao tenantDao;
    @Autowired
    private IPermissionService permissionService;

    /**
     * 创建访问令牌，明文只在创建时返回一次
     * @param userTokenVO 令牌参数
     * @return 明文令牌
     */
    @Override
    public ResultData<String> createToken(UserTokenVO userTokenVO) {
        ResultData<String> result = new ResultData<>();
        if (userTokenVO == null || StringUtil.isBlank(userTokenVO.getName())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            result.setErrorCode(ErrorCodeEnum.NOT_LOGIN);
            return result;
        }
        int expireDays = userTokenVO.getExpireDays() == null ? DEFAULT_EXPIRE_DAYS : userTokenVO.getExpireDays();
        if (expireDays < 1) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (expireDays > MAX_EXPIRE_DAYS) {
            expireDays = MAX_EXPIRE_DAYS;
        }
        String rawToken = this.generateRawToken();
        UserToken userToken = new UserToken();
        userToken.setUserId(userId);
        userToken.setName(userTokenVO.getName().trim());
        userToken.setTokenHash(this.sha256(rawToken));
        userToken.setTokenPrefix(rawToken.substring(0, PREFIX_LENGTH));
        long expireMillis = System.currentTimeMillis() + expireDays * 24L * 60 * 60 * 1000;
        userToken.setExpiresDt(new Timestamp(expireMillis));
        int count = userTokenDao.insertDB(userToken);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.INSERT_DATA_FAIL);
            return result;
        }
        logger.info("user token created, userId={}, tokenId={}, prefix={}", userId, userToken.getId(), userToken.getTokenPrefix());
        result.setData(rawToken);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 分页查询我的访问令牌
     * @param query 查询参数
     * @return 令牌列表
     */
    @Override
    public ResultData<PageResult<UserTokenResult>> pageTokenList(UserTokenQuery query) {
        ResultData<PageResult<UserTokenResult>> result = new ResultData<>();
        if (query == null) {
            query = new UserTokenQuery();
        }
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            result.setErrorCode(ErrorCodeEnum.NOT_LOGIN);
            return result;
        }
        query.setUserId(userId);
        PageResult<UserTokenResult> pageResult = super.pageList(query);
        result.setData(pageResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 吊销访问令牌
     * @param userTokenVO 令牌参数
     * @return 吊销结果
     */
    @Override
    public ResultData<Void> revokeToken(UserTokenVO userTokenVO) {
        ResultData<Void> result = new ResultData<>();
        if (userTokenVO == null || userTokenVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            result.setErrorCode(ErrorCodeEnum.NOT_LOGIN);
            return result;
        }
        UserTokenQuery query = new UserTokenQuery();
        query.setId(userTokenVO.getId());
        query.setUserId(userId);
        UserTokenResult existToken = userTokenDao.queryUserToken(query);
        if (existToken == null) {
            result.setErrorCode(ErrorCodeEnum.USER_TOKEN_INVALID);
            return result;
        }
        UserToken userToken = new UserToken();
        userToken.setId(existToken.getId());
        int count = userTokenDao.deleteDBById(userToken);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.DELETE_DATA_FAIL);
            return result;
        }
        result.setObjId(existToken.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 用明文令牌换取登录会话
     * @param rawToken 明文令牌
     * @return 会话，令牌无效返回 null
     */
    @Override
    public Session resolveSession(String rawToken) {
        if (StringUtil.isBlank(rawToken)) {
            return null;
        }
        UserTokenQuery query = new UserTokenQuery();
        query.setTokenHash(this.sha256(rawToken.trim()));
        UserTokenResult existToken = userTokenDao.queryUserToken(query);
        if (existToken == null) {
            logger.warn("resolve token failed, token not found");
            return null;
        }
        Date expiresDt = existToken.getExpiresDt();
        if (expiresDt != null && expiresDt.before(new Date())) {
            logger.warn("resolve token failed, token expired, tokenId={}", existToken.getId());
            return null;
        }
        UserQuery userQuery = new UserQuery();
        userQuery.setId(existToken.getUserId());
        UserResult userResult = userDao.queryUser(userQuery);
        if (userResult == null) {
            return null;
        }
        Integer status = userResult.getStatus();
        if (status != null && status != StatusEnum.NORMAL.getValue()) {
            logger.warn("resolve token failed, user disabled, userId={}", userResult.getId());
            return null;
        }
        Session session = new Session();
        session.setSessionId("token_" + existToken.getId());
        session.setUserId(userResult.getId());
        session.setTenantId(userResult.getCurrentTenantId());
        session.setDeptId(userResult.getDeptId());
        session.setAccountType(userResult.getAccountType());
        session.setRoleType(userResult.getRoleType());
        session.setSessionVersion(ObjectCacheKey.SESSION_VERSION);
        session.setLoginTime(System.currentTimeMillis());
        permissionService.loadPermission(session);
        this.supplyDeptIds(session);
        userTokenDao.updateTokenLastUsedDt(existToken.getId(), new Timestamp(System.currentTimeMillis()));
        return session;
    }

    /**
     * 查询当前令牌对应的用户信息
     * @return 用户信息
     */
    @Override
    public ResultData<UserResult> queryTokenUser() {
        ResultData<UserResult> result = new ResultData<>();
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            result.setErrorCode(ErrorCodeEnum.NOT_LOGIN);
            return result;
        }
        UserQuery userQuery = new UserQuery();
        userQuery.setId(userId);
        UserResult userResult = userDao.queryUser(userQuery);
        if (userResult == null) {
            result.setErrorCode(ErrorCodeEnum.USER_NOT_EXIST);
            return result;
        }
        userResult.setPassword(null);
        userResult.setDeptName(this.queryDeptName(userResult.getDeptId()));
        userResult.setTenantName(this.queryTenantName(userResult.getCurrentTenantId()));
        userResult.setPermissions(SessionHolder.getCurrentPermissions());
        result.setData(userResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询令牌数量
     * @param query 查询参数
     * @return 数量
     */
    @Override
    protected int queryCount(UserTokenQuery query) {
        return userTokenDao.queryUserTokenCount(query);
    }

    /**
     * 查询令牌列表
     * @param query 查询参数
     * @return 令牌列表
     */
    @Override
    protected List<UserTokenResult> queryList(UserTokenQuery query) {
        return userTokenDao.queryUserTokenList(query);
    }

    /**
     * 补充部门祖先id，供数据权限使用
     * @param session 登录会话
     */
    private void supplyDeptIds(Session session) {
        if (session.getDeptId() == null) {
            return;
        }
        DepartmentQuery departmentQuery = new DepartmentQuery();
        departmentQuery.setTenantId(session.getTenantId());
        departmentQuery.setId(session.getDeptId());
        DepartmentResult department = departmentDao.queryDepartment(departmentQuery);
        if (department == null) {
            return;
        }
        departmentQuery.setId(null);
        departmentQuery.setCode(department.getCode());
        List<DepartmentResult> departmentList = departmentDao.queryDepartmentList(departmentQuery);
        String deptIds = StringUtil.join(departmentList.stream().map(DepartmentResult::getId).toList(), ",");
        session.setDeptIds(deptIds);
    }

    /**
     * 查询部门名称，供插件展示当前用户归属
     * @param deptId 部门id
     * @return 部门名称，查不到返回null
     */
    private String queryDeptName(Long deptId) {
        if (deptId == null) {
            return null;
        }
        DepartmentQuery departmentQuery = new DepartmentQuery();
        departmentQuery.setId(deptId);
        DepartmentResult departmentResult = departmentDao.queryDepartment(departmentQuery);
        if (departmentResult == null) {
            return null;
        }
        return departmentResult.getName();
    }

    /**
     * 查询租户名称，单条查询查不到时退化为列表查询，避免租户状态过滤导致名称丢失
     * @param tenantId 租户id
     * @return 租户名称，查不到返回null
     */
    private String queryTenantName(Long tenantId) {
        if (tenantId == null) {
            return null;
        }
        TenantQuery tenantQuery = new TenantQuery();
        tenantQuery.setId(tenantId);
        TenantResult tenantResult = tenantDao.queryTenant(tenantQuery);
        if (tenantResult != null && tenantResult.getName() != null) {
            return tenantResult.getName();
        }
        TenantQuery listQuery = new TenantQuery();
        listQuery.setIds(Collections.singletonList(tenantId));
        listQuery.setPage(false);
        List<TenantResult> tenantList = tenantDao.queryTenantList(listQuery);
        if (tenantList == null || tenantList.isEmpty()) {
            return null;
        }
        return tenantList.get(0).getName();
    }

    /**
     * 生成明文令牌
     * @return 明文令牌
     */
    private String generateRawToken() {
        String randomPart = UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
        return "lk_" + randomPart;
    }

    /**
     * 计算令牌哈希
     * @param value 明文
     * @return 十六进制哈希
     */
    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(bytes.length * 2);
            for (byte item : bytes) {
                builder.append(String.format("%02x", item & 0xff));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException e) {
            logger.error("sha256 not supported", e);
            throw new BaseException(ErrorCodeEnum.SYSTEM_ERROR);
        }
    }
}
