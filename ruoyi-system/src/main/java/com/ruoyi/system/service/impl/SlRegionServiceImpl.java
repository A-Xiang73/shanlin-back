package com.ruoyi.system.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.SlRegion;
import com.ruoyi.system.mapper.SlRegionMapper;
import com.ruoyi.system.service.ISlRegionService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 地区表Service业务层处理
 * 
 * @author axiang
 * @date 2026-01-11
 */
@Service
public class SlRegionServiceImpl implements ISlRegionService 
{
    @Autowired
    private SlRegionMapper slRegionMapper;

    /**
     * 查询地区表
     * 
     * @param id 地区表主键
     * @return 地区表
     */
    @Override
    public SlRegion selectSlRegionById(Long id)
    {
        return slRegionMapper.selectSlRegionById(id);
    }

    /**
     * 查询地区表列表
     * 
     * @param slRegion 地区表
     * @return 地区表
     */
    @Override
    public List<SlRegion> selectSlRegionList(SlRegion slRegion) {
        List<SlRegion> regions = slRegionMapper.selectSlRegionList(slRegion);
        List<SlRegion> tree = buildRegionTree(regions);
        return tree;
    }

    public List<SlRegion> buildRegionTree(List<SlRegion> regions) {
        if (regions == null || regions.isEmpty()) {
            return new ArrayList<>();
        }

        // 创建 Map 用于快速查找节点
        Map<String, SlRegion> nodeMap = new HashMap<>();
        List<SlRegion> rootNodes = new ArrayList<>();

        // 首先将所有节点放入 Map（需要转换为VO）
        for (SlRegion region : regions) {
            SlRegion regionVo = new SlRegion();
            BeanUtils.copyProperties(region, regionVo);
            nodeMap.put(region.getCode(), regionVo);
        }

        // 构建父子关系
        for (SlRegion region : regions) {
            String parentCode = region.getParentCode();
            SlRegion regionVo = nodeMap.get(region.getCode());

            if (parentCode == null || parentCode.isEmpty() || "0".equals(parentCode)) {
                // 根节点
                rootNodes.add(regionVo);
            } else {
                // 查找父节点
                SlRegion parentNode = nodeMap.get(parentCode);
                if (parentNode != null) {
                    // 初始化子节点列表
                    if (parentNode.getChildren() == null) {
                        parentNode.setChildren(new ArrayList<>());
                    }
                    parentNode.getChildren().add(regionVo);
                } else {
                    // 按条件筛选时父节点可能不在结果集中，直接作为根节点展示
                    rootNodes.add(regionVo);
                }
            }
        }

        return rootNodes;
    }

    /**
     * 新增地区表（根据上级区域自动计算地区码与区域级别）
     *
     * @param slRegion 地区表
     * @return 结果
     */
    @Override
    public synchronized int insertSlRegion(SlRegion slRegion)
    {
        if (slRegion == null || StringUtils.isBlank(slRegion.getName())) {
            throw new ServiceException("区域名称不能为空");
        }
        String trimmedName = slRegion.getName().trim();
        String parentCode = StringUtils.isBlank(slRegion.getParentCode()) ? "0" : slRegion.getParentCode().trim();

        List<SlRegion> allRegions = slRegionMapper.selectSlRegionList(new SlRegion());
        Set<String> usedCodes = new HashSet<>();
        SlRegion parentRegion = null;
        for (SlRegion region : allRegions) {
            if (StringUtils.isNotBlank(region.getCode())) {
                usedCodes.add(region.getCode().trim());
            }
            if (!"0".equals(parentCode) && parentCode.equals(region.getCode())) {
                parentRegion = region;
            }
        }

        long level;
        if ("0".equals(parentCode)) {
            level = 1L;
        } else {
            if (parentRegion == null) {
                throw new ServiceException("上级区域不存在，请重新选择");
            }
            level = parentRegion.getLevel() != null
                    ? parentRegion.getLevel() + 1L
                    : (long) (parentCode.length() / 2 + 1);
        }

        for (SlRegion region : allRegions) {
            String siblingParent = StringUtils.isBlank(region.getParentCode()) ? "0" : region.getParentCode().trim();
            if (parentCode.equals(siblingParent)
                    && region.getName() != null
                    && trimmedName.equalsIgnoreCase(region.getName().trim())) {
                throw new ServiceException("该上级区域下已存在同名区域「" + trimmedName + "」");
            }
        }

        String nextCode = generateNextRegionCode(parentCode, allRegions, usedCodes);
        slRegion.setName(trimmedName);
        slRegion.setParentCode(parentCode);
        slRegion.setLevel(level);
        slRegion.setCode(nextCode);
        return slRegionMapper.insertSlRegion(slRegion);
    }

    private String generateNextRegionCode(String parentCode, List<SlRegion> allRegions, Set<String> usedCodes) {
        String prefix = "0".equals(parentCode) ? "" : parentCode;
        int expectedLength = prefix.length() + 2;
        int maxSeq = 0;

        for (SlRegion region : allRegions) {
            String siblingParent = StringUtils.isBlank(region.getParentCode()) ? "0" : region.getParentCode().trim();
            String code = region.getCode() == null ? "" : region.getCode().trim();
            if (parentCode.equals(siblingParent) && code.startsWith(prefix) && code.length() == expectedLength) {
                String suffix = code.substring(prefix.length());
                if (suffix.matches("\\d{2}")) {
                    int seq = Integer.parseInt(suffix);
                    if (seq > maxSeq) {
                        maxSeq = seq;
                    }
                }
            }
        }

        for (int seq = maxSeq + 1; seq <= 99; seq++) {
            String candidate = prefix + String.format("%02d", seq);
            if (!usedCodes.contains(candidate)) {
                return candidate;
            }
        }
        for (int seq = 1; seq <= maxSeq; seq++) {
            String candidate = prefix + String.format("%02d", seq);
            if (!usedCodes.contains(candidate)) {
                return candidate;
            }
        }
        throw new ServiceException("该上级区域下的子区域编号已达上限（最多99个）");
    }

    /**
     * 修改地区表（保持编码与层级不变，避免影响已关联的商家与票据）
     *
     * @param slRegion 地区表
     * @return 结果
     */
    @Override
    public int updateSlRegion(SlRegion slRegion)
    {
        if (slRegion == null || slRegion.getId() == null) {
            throw new ServiceException("区域ID不能为空");
        }
        if (StringUtils.isBlank(slRegion.getName())) {
            throw new ServiceException("区域名称不能为空");
        }
        SlRegion existing = slRegionMapper.selectSlRegionById(slRegion.getId());
        if (existing == null) {
            throw new ServiceException("区域不存在或已被删除");
        }
        String trimmedName = slRegion.getName().trim();
        String existingParent = StringUtils.isBlank(existing.getParentCode()) ? "0" : existing.getParentCode().trim();
        List<SlRegion> allRegions = slRegionMapper.selectSlRegionList(new SlRegion());
        for (SlRegion region : allRegions) {
            if (Objects.equals(region.getId(), existing.getId())) {
                continue;
            }
            String siblingParent = StringUtils.isBlank(region.getParentCode()) ? "0" : region.getParentCode().trim();
            if (existingParent.equals(siblingParent)
                    && region.getName() != null
                    && trimmedName.equalsIgnoreCase(region.getName().trim())) {
                throw new ServiceException("该上级区域下已存在同名区域「" + trimmedName + "」");
            }
        }

        SlRegion toUpdate = new SlRegion();
        toUpdate.setId(existing.getId());
        toUpdate.setName(trimmedName);
        return slRegionMapper.updateSlRegion(toUpdate);
    }

    /**
     * 批量删除地区表
     * 
     * @param ids 需要删除的地区表主键
     * @return 结果
     */
    @Override
    public int deleteSlRegionByIds(Long[] ids)
    {
        return slRegionMapper.deleteSlRegionByIds(ids);
    }

    /**
     * 删除地区表信息
     * 
     * @param id 地区表主键
     * @return 结果
     */
    @Override
    public int deleteSlRegionById(Long id)
    {
        return slRegionMapper.deleteSlRegionById(id);
    }
}
