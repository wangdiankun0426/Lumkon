package com.lumkon.manage.auth.impl;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.result.AgreementDocResult;
import com.lumkon.common.bean.sys.result.AgreementResult;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.manage.auth.IAgreementService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;

import java.nio.charset.StandardCharsets;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-29 10:00:00
 * 用户协议与隐私政策服务，内容来自 classpath 资源文件，懒加载后内存缓存
 */
@Service
public class AgreementServiceImpl implements IAgreementService {
    private final static Logger logger = LoggerFactory.getLogger(AgreementServiceImpl.class);

    /**
     * 协议资源文件路径，测试场景可注入替换
     */
    private String agreementResource = "agreement/agreement.json";

    /**
     * 协议内容缓存，加载失败不缓存，下次调用自动重试
     */
    private volatile AgreementResult cachedAgreement;

    /**
     * 缓存加载锁
     */
    private final Object loadLock = new Object();

    /**
     * 查询全量用户协议与隐私政策
     * @return 协议内容
     */
    @Override
    public ResultData<AgreementResult> queryAgreement() {
        ResultData<AgreementResult> result = new ResultData<>();
        AgreementResult data = this.getCachedAgreement();
        if (data == null) {
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
            return result;
        }
        result.setData(data);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 双检锁获取协议缓存
     * @return 协议内容，加载失败返回null
     */
    private AgreementResult getCachedAgreement() {
        AgreementResult data = this.cachedAgreement;
        if (data != null) {
            return data;
        }
        synchronized (this.loadLock) {
            data = this.cachedAgreement;
            if (data != null) {
                return data;
            }
            data = this.loadAgreement();
            this.cachedAgreement = data;
            return data;
        }
    }

    /**
     * 读取并校验协议资源
     * @return 协议内容，读取或校验失败返回null
     */
    private AgreementResult loadAgreement() {
        String text = this.readResourceText();
        if (StringUtil.isBlank(text)) {
            return null;
        }
        AgreementResult data = this.parseAgreement(text);
        if (data == null) {
            return null;
        }
        boolean valid = this.validateAgreement(data);
        if (!valid) {
            logger.error("agreement content invalid, path={}", this.agreementResource);
            return null;
        }
        return data;
    }

    /**
     * 解析协议json
     * @param text 协议json文本
     * @return 协议内容，解析失败返回null
     */
    private AgreementResult parseAgreement(String text) {
        try {
            AgreementResult data = JsonUtil.toObject(text, AgreementResult.class);
            return data;
        } catch (Exception e) {
            logger.error("parse agreement json failed, path={}, errMsg={}", this.agreementResource, e.getMessage(), e);
            return null;
        }
    }

    /**
     * 读取 classpath 协议资源文本
     * @return 资源文本，读取失败返回null
     */
    private String readResourceText() {
        try {
            ClassPathResource resource = new ClassPathResource(this.agreementResource);
            String text = StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
            return text;
        } catch (Exception e) {
            logger.error("read agreement resource failed, path={}, errMsg={}", this.agreementResource, e.getMessage(), e);
            return null;
        }
    }

    /**
     * 校验协议内容完整性
     * @param data 协议内容
     * @return 是否合法
     */
    private boolean validateAgreement(AgreementResult data) {
        boolean versionOk = StringUtil.isNotBlank(data.getVersion());
        boolean serviceOk = this.validateDoc(data.getService());
        boolean privacyOk = this.validateDoc(data.getPrivacy());
        return versionOk && serviceOk && privacyOk;
    }

    /**
     * 校验单篇协议完整性
     * @param doc 单篇协议
     * @return 是否合法
     */
    private boolean validateDoc(AgreementDocResult doc) {
        if (doc == null) {
            return false;
        }
        boolean titleOk = StringUtil.isNotBlank(doc.getTitle());
        boolean sectionsOk = doc.getSections() != null && !doc.getSections().isEmpty();
        return titleOk && sectionsOk;
    }
}
