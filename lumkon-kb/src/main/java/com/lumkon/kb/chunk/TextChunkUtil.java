package com.lumkon.kb.chunk;

import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;

import com.lumkon.common.enums.ChunkStrategyEnum;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.splitter.DocumentByCharacterSplitter;
import dev.langchain4j.data.document.splitter.DocumentByLineSplitter;
import dev.langchain4j.data.document.splitter.DocumentByParagraphSplitter;
import dev.langchain4j.data.document.splitter.DocumentBySentenceSplitter;
import dev.langchain4j.data.document.splitter.DocumentByWordSplitter;
import dev.langchain4j.data.segment.TextSegment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026/7/25 20:47
 */
public class TextChunkUtil {
    private final static Logger logger = LoggerFactory.getLogger(TextChunkUtil.class);

    // 切块大小
    private static final int MAX_CHUNK_LEN = 250;
    // 重叠大小
    private static final int MAX_OVERLAP_LEN = 20;

    // 合并多个换行、空格、井号、制表符
    private static final Pattern[] PATTERNS = {
            Pattern.compile("\\n+"),
            Pattern.compile(" +"),
            Pattern.compile("#+"),
            Pattern.compile("\\t+")
    };

    private static final String[] REPLACEMENTS = {
            "\n", " ", "", ""
    };

    // Markdown表格分隔行
    private static final Pattern TABLE_SEPARATOR = Pattern.compile("^\\|[\\s:|-]+\\|$");
    // 表格标题前缀
    private static final String TABLE_TITLE_PREFIX = "【表格：";

    /**
     * 将文本切分为不超过 MAX_CHUNK_LEN 的块（默认按段落分割）
     * @param content 待切分的文本
     * @param size 切块大小
     * @param overlap 重叠大小
     * @return 切分后的字符串列表
     */
    public static List<String> handleChunk(String content, Integer size, Integer overlap) {
        return handleChunk(content, size, overlap, null);
    }

    /**
     * 将文本切分为不超过指定大小的块
     * @param content 待切分的文本
     * @param size 切块大小
     * @param overlap 重叠大小
     * @param strategy 分块策略（null则使用默认的PARAGRAPH）
     * @return 切分后的字符串列表
     */
    public static List<String> handleChunk(String content, Integer size, Integer overlap, String strategy) {
        try {
            if (StringUtil.isBlank(content)) {
                return new ArrayList<>();
            }
            if (size == null) {
                size = MAX_CHUNK_LEN;
            }
            if (overlap == null) {
                overlap = MAX_OVERLAP_LEN;
            }
            // 获取分块策略
            ChunkStrategyEnum strategyEnum = ChunkStrategyEnum.indexOf(strategy);
            // 创建分割器
            DocumentSplitter splitter = createSplitter(strategyEnum, size, overlap);
            List<String> chunks = new ArrayList<>();
            String[] lines = content.split("\n", -1);
            StringBuilder textBuffer = new StringBuilder();
            int i = 0;
            while (i < lines.length) {
                String line = lines[i].trim();
                boolean titledTable = line.startsWith(TABLE_TITLE_PREFIX) && isTableHeader(lines, i + 1);
                boolean bareTable = isTableHeader(lines, i);
                if (!titledTable && !bareTable) {
                    textBuffer.append(lines[i]).append("\n");
                    i++;
                    continue;
                }
                String bufferedText = textBuffer.toString();
                textBuffer.setLength(0);
                List<String> textChunks = splitText(bufferedText, splitter);
                chunks.addAll(textChunks);
                StringBuilder tableBuffer = new StringBuilder();
                if (titledTable) {
                    tableBuffer.append(lines[i]).append("\n");
                    i++;
                }
                while (i < lines.length && lines[i].trim().startsWith("|")) {
                    tableBuffer.append(lines[i]).append("\n");
                    i++;
                }
                String tableText = tableBuffer.toString();
                List<String> tableChunks = splitTable(tableText, size);
                chunks.addAll(tableChunks);
            }
            String remainingText = textBuffer.toString();
            List<String> remainingChunks = splitText(remainingText, splitter);
            chunks.addAll(remainingChunks);
            return chunks;
        } catch (Exception e) {
            logger.error("handleChunk error", e);
            return new ArrayList<>();
        }
    }

    /**
     * 普通文本走分割器并清洗
     * @param text 文本
     * @param splitter 分割器
     * @return 分块列表
     */
    private static List<String> splitText(String text, DocumentSplitter splitter) {
        List<String> chunks = new ArrayList<>();
        if (StringUtil.isBlank(text)) {
            return chunks;
        }
        Document document = Document.from(text);
        List<TextSegment> segments = splitter.split(document);
        if (CollectionUtil.isEmpty(segments)) {
            return chunks;
        }
        for (TextSegment segment : segments) {
            String segmentText = segment.text();
            for (int i = 0; i < PATTERNS.length; i++) {
                segmentText = PATTERNS[i].matcher(segmentText).replaceAll(REPLACEMENTS[i]);
            }
            if (!segmentText.trim().isEmpty()) {
                chunks.add(segmentText);
            }
        }
        return chunks;
    }

    /**
     * 表格原子分块，超长表按行组切并重复标题表头
     * @param tableText 表格文本
     * @param size 分块大小
     * @return 分块列表
     */
    private static List<String> splitTable(String tableText, int size) {
        List<String> chunks = new ArrayList<>();
        String trimmed = tableText.trim();
        if (trimmed.isEmpty()) {
            return chunks;
        }
        if (trimmed.length() <= size) {
            chunks.add(trimmed);
            return chunks;
        }
        String[] lines = trimmed.split("\n");
        int prefixEnd = 2;
        if (lines[0].startsWith(TABLE_TITLE_PREFIX)) {
            prefixEnd = 3;
        }
        if (lines.length <= prefixEnd) {
            chunks.add(trimmed);
            return chunks;
        }
        StringBuilder prefixBuilder = new StringBuilder();
        for (int i = 0; i < prefixEnd; i++) {
            prefixBuilder.append(lines[i]).append("\n");
        }
        String prefix = prefixBuilder.toString();
        StringBuilder group = new StringBuilder(prefix);
        for (int i = prefixEnd; i < lines.length; i++) {
            String row = lines[i];
            boolean overflow = group.length() + row.length() + 1 > size && group.length() > prefix.length();
            if (overflow) {
                String groupText = group.toString().trim();
                chunks.add(groupText);
                group = new StringBuilder(prefix);
            }
            group.append(row).append("\n");
        }
        if (group.length() > prefix.length()) {
            String groupText = group.toString().trim();
            chunks.add(groupText);
        }
        return chunks;
    }

    /**
     * 判断指定行是否为表格表头行
     * @param lines 文本行数组
     * @param index 行下标
     * @return 是否表头行
     */
    private static boolean isTableHeader(String[] lines, int index) {
        if (index < 0 || index + 1 >= lines.length) {
            return false;
        }
        String header = lines[index].trim();
        String separator = lines[index + 1].trim();
        boolean headerMatch = header.startsWith("|");
        boolean separatorMatch = TABLE_SEPARATOR.matcher(separator).matches();
        return headerMatch && separatorMatch;
    }

    /**
     * 创建分割器
     * @param strategy 分块策略
     * @param size 分块大小
     * @param overlap 重叠大小
     * @return 分割器实例
     */
    private static DocumentSplitter createSplitter(ChunkStrategyEnum strategy, int size, int overlap) {
        return switch (strategy) {
            case LINE -> new DocumentByLineSplitter(size, overlap);
            case SENTENCE -> new DocumentBySentenceSplitter(size, overlap);
            case WORD -> new DocumentByWordSplitter(size, overlap);
            case CHARACTER -> new DocumentByCharacterSplitter(size, overlap);
            default -> new DocumentByParagraphSplitter(size, overlap);
        };
    }

}
