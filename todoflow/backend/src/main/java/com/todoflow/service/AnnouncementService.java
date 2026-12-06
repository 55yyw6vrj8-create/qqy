package com.todoflow.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.todoflow.common.BusinessException;
import com.todoflow.common.UserContext;
import com.todoflow.dto.AnnouncementDTO;
import com.todoflow.dto.AnnouncementVO;
import com.todoflow.entity.Announcement;
import com.todoflow.mapper.AnnouncementMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 公告服务：公开读取只返回已发布，管理端可见草稿
 */
@Service
@RequiredArgsConstructor
public class AnnouncementService {

    private final AnnouncementMapper announcementMapper;

    /**
     * 公开列表：仅已发布，置顶优先、时间倒序
     */
    public List<AnnouncementVO> publicList() {
        return announcementMapper.selectList(Wrappers.<Announcement>lambdaQuery()
                        .eq(Announcement::getStatus, "PUBLISHED")
                        .orderByDesc(Announcement::getTop)
                        .orderByDesc(Announcement::getCreatedAt))
                .stream()
                .map(AnnouncementVO::from)
                .collect(Collectors.toList());
    }

    /**
     * 管理端列表：全部状态，草稿也能看到
     */
    public List<AnnouncementVO> adminList() {
        return announcementMapper.selectList(Wrappers.<Announcement>lambdaQuery()
                        .orderByDesc(Announcement::getTop)
                        .orderByDesc(Announcement::getCreatedAt))
                .stream()
                .map(AnnouncementVO::from)
                .collect(Collectors.toList());
    }

    @Transactional
    public AnnouncementVO create(AnnouncementDTO dto) {
        Announcement announcement = new Announcement();
        announcement.setTitle(dto.getTitle().trim());
        announcement.setContent(dto.getContent());
        announcement.setStatus(normalizeStatus(dto.getStatus()));
        announcement.setTop(dto.getTop() == null ? 0 : dto.getTop());
        announcement.setCreatedBy(UserContext.getUserId());
        announcementMapper.insert(announcement);
        return AnnouncementVO.from(announcementMapper.selectById(announcement.getId()));
    }

    @Transactional
    public AnnouncementVO update(Long id, AnnouncementDTO dto) {
        Announcement announcement = require(id);
        announcement.setTitle(dto.getTitle().trim());
        announcement.setContent(dto.getContent());
        if (dto.getStatus() != null && !dto.getStatus().isBlank()) {
            announcement.setStatus(normalizeStatus(dto.getStatus()));
        }
        if (dto.getTop() != null) {
            announcement.setTop(dto.getTop());
        }
        announcementMapper.updateById(announcement);
        return AnnouncementVO.from(announcementMapper.selectById(id));
    }

    @Transactional
    public void delete(Long id) {
        require(id);
        announcementMapper.deleteById(id);
    }

    private Announcement require(Long id) {
        Announcement announcement = announcementMapper.selectById(id);
        if (announcement == null) {
            throw new BusinessException(404, "公告不存在");
        }
        return announcement;
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return "PUBLISHED";
        }
        String upper = status.toUpperCase();
        if (!"PUBLISHED".equals(upper) && !"DRAFT".equals(upper)) {
            throw new BusinessException(400, "公告状态只能是 PUBLISHED 或 DRAFT");
        }
        return upper;
    }
}
