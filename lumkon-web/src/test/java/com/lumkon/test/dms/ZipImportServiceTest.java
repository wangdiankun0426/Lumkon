package com.lumkon.test.dms;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.dms.result.ZipImportResult;
import com.lumkon.common.utils.FileUtil;
import com.lumkon.dms.service.IDocumentCategoryService;
import com.lumkon.dms.service.IDocumentService;
import com.lumkon.dms.service.impl.DmsUploadServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 21:00:00
 * zip整包导入测试，覆盖编码探测、目录建分类、跳过与失败清单
 */
public class ZipImportServiceTest {
    private static final Long OWNER_KB_ID = 100000000014L;
    private DmsUploadServiceImpl dmsService;
    private IDocumentCategoryService docCategoryService;
    private IDocumentService documentService;
    private File tmpDir;

    @BeforeEach
    void setUp() throws Exception {
        dmsService = new DmsUploadServiceImpl();
        docCategoryService = mock(IDocumentCategoryService.class);
        documentService = mock(IDocumentService.class);
        FileUtil fileUtil = mock(FileUtil.class);
        tmpDir = Files.createTempDirectory("lumkon-zip-test").toFile();
        AtomicInteger seq = new AtomicInteger();
        when(fileUtil.generateFilePath(any(), anyString())).thenAnswer(invocation -> {
            File target = new File(tmpDir, "stored-" + seq.incrementAndGet() + "." + invocation.getArgument(1, String.class).substring(invocation.getArgument(1, String.class).lastIndexOf('.') + 1));
            return target.getPath();
        });
        when(fileUtil.getFileExt(anyString())).thenAnswer(invocation -> {
            String name = invocation.getArgument(0, String.class);
            int dot = name.lastIndexOf('.');
            return dot < 0 ? "" : name.substring(dot + 1);
        });
        ReflectionTestUtils.setField(dmsService, "documentCategoryService", docCategoryService);
        ReflectionTestUtils.setField(dmsService, "documentService", documentService);
        ReflectionTestUtils.setField(dmsService, "fileUtil", fileUtil);
        ReflectionTestUtils.setField(dmsService, "docsPath", tmpDir.getPath());
        when(docCategoryService.queryCategoryByName(anyLong(), anyLong(), anyString())).thenReturn(null);
        when(docCategoryService.ensureCategory(eq(OWNER_KB_ID), anyLong(), anyString())).thenReturn(500000000019L);
        ResultData<Long> okDoc = new ResultData<>();
        okDoc.setCode(ResultData.OK);
        okDoc.setData(900000000009L);
        when(documentService.createDocument(anyString(), anyString(), anyLong(), anyString(), anyLong(), any())).thenReturn(okDoc);
    }

    @AfterEach
    void tearDown() {
        deleteRecursively(tmpDir);
    }

    /**
     * 验证UTF-8名zip探测为UTF-8：中文目录建一级分类，根文件未分类，exe后缀跳过，__MACOSX静默忽略
     */
    @Test
    void shouldImportUtf8ZipAndBuildCategories() throws Exception {
        File zipFile = new File(tmpDir, "utf8.zip");
        try (OutputStream os = new FileOutputStream(zipFile);
             ZipOutputStream zos = new ZipOutputStream(os, StandardCharsets.UTF_8)) {
            putEntry(zos, "__MACOSX/._x.md", "junk");
            putEntry(zos, "01-产品与市场/01-产品定位.md", "定位内容");
            putEntry(zos, "README.txt", "根文件");
            putEntry(zos, "setup.exe", "二进制");
        }
        Charset charset = ReflectionTestUtils.invokeMethod(dmsService, "detectZipCharset", zipFile);
        assertEquals(StandardCharsets.UTF_8, charset);
        ZipImportResult result = ReflectionTestUtils.invokeMethod(dmsService, "readZipAndImport", zipFile, charset, OWNER_KB_ID);
        assertEquals(2, result.getCreatedCount().intValue());
        assertEquals(1, result.getCreatedCategoryCount().intValue());
        assertEquals(1, result.getSkippedFiles().size());
        assertEquals("setup.exe", result.getSkippedFiles().get(0));
        assertEquals(0, result.getFailedFiles().size());
        verify(documentService).createDocument(eq("README.txt"), eq("txt"), anyLong(), anyString(), eq(OWNER_KB_ID), isNull());
        verify(docCategoryService).ensureCategory(OWNER_KB_ID, 0L, "01-产品与市场");
    }

    /**
     * 验证GBK名zip（无UTF-8标志位）探测后按GBK重开可还原中文目录名
     */
    @Test
    void shouldDetectGbkZipAndReadChineseNames() throws Exception {
        File zipFile = new File(tmpDir, "gbk.zip");
        Charset gbk = Charset.forName("GBK");
        try (OutputStream os = new FileOutputStream(zipFile);
             ZipOutputStream zos = new ZipOutputStream(os, gbk)) {
            putEntry(zos, "02-市场与竞品/竞品对比.md", "竞品");
        }
        Charset detected = ReflectionTestUtils.invokeMethod(dmsService, "detectZipCharset", zipFile);
        assertEquals(gbk, detected);
        ZipImportResult result = ReflectionTestUtils.invokeMethod(dmsService, "readZipAndImport", zipFile, detected, OWNER_KB_ID);
        assertEquals(1, result.getCreatedCount().intValue());
        verify(docCategoryService).ensureCategory(OWNER_KB_ID, 0L, "02-市场与竞品");
    }

    /**
     * 验证嵌套目录逐级建分类且子级挂父分类id
     */
    @Test
    void shouldEnsureNestedCategoriesWithParentChain() throws Exception {
        File zipFile = new File(tmpDir, "nested.zip");
        try (OutputStream os = new FileOutputStream(zipFile);
             ZipOutputStream zos = new ZipOutputStream(os, StandardCharsets.UTF_8)) {
            putEntry(zos, "01-产品/子目录/文档.md", "内容");
        }
        when(docCategoryService.ensureCategory(eq(OWNER_KB_ID), eq(0L), eq("01-产品"))).thenReturn(100000000019L);
        when(docCategoryService.ensureCategory(eq(OWNER_KB_ID), eq(100000000019L), eq("子目录"))).thenReturn(200000000019L);
        ZipImportResult result = ReflectionTestUtils.invokeMethod(dmsService, "readZipAndImport", zipFile, StandardCharsets.UTF_8, OWNER_KB_ID);
        assertEquals(1, result.getCreatedCount().intValue());
        verify(docCategoryService).ensureCategory(OWNER_KB_ID, 0L, "01-产品");
        verify(docCategoryService).ensureCategory(OWNER_KB_ID, 100000000019L, "子目录");
    }

    /**
     * 放入一个文本条目
     * @param zos zip输出流
     * @param name 条目名
     * @param content 内容
     * @throws Exception 写入失败
     */
    private void putEntry(ZipOutputStream zos, String name, String content) throws Exception {
        ZipEntry entry = new ZipEntry(name);
        zos.putNextEntry(entry);
        zos.write(content.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    /**
     * 递归删除临时目录
     * @param dir 目录
     */
    private void deleteRecursively(File dir) {
        File[] files = dir.listFiles();
        if (files != null) {
            for (File file : files) {
                deleteRecursively(file);
            }
        }
        dir.delete();
    }
}
