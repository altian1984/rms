package com.dao.traffic.larea;



import com.dao.common.ResultCode;
import com.dao.common.dto.PageResponseDTO;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.area.entity.LArea;
import com.dao.traffic.estop.entity.EStopType;
import com.dao.traffic.estop.entity.LogType;
import com.dao.traffic.larea.entity.LAreaLog;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class LAreaService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private LAreaRepository lAreaRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private LAreaLogRepository lAreaLogRepository;

    @Autowired
    private FormTemplateService formTemplateService;

    @LazyInjectOnce
    private MatrixMapService matrixMapService;


    /**
     * 保存区域操作日志
     *
     * @param siteId
     * @param lArea
     * @param logType
     * @param user
     */
    public void saveLAreaLog(Integer siteId, LArea lArea, LogType logType, String user) {
        if (null != lArea) {
            LAreaLog lAreaLog = new LAreaLog();
            if (null != lArea) {
                lAreaLog.setCode(lArea.getCode());
                lAreaLog.setAreaCode(lArea.getAreaCode());
                lAreaLog.setGroup(lArea.getGroup());
                lAreaLog.setMapId(lArea.getMapId());
            }
            lAreaLog.setLogType(logType);
            lAreaLog.setSiteId(siteId);
            lAreaLog.setOperator(user);
            lAreaLogRepository.save(lAreaLog);
        }
    }

    /**
     * 查询区域操作日志
     *
     * @param siteId
     * @param pageParamBaseDTO
     *
     */
    public PageResponseDTO<LAreaLog> getLAreaLogs(Integer siteId, LAreaPageParamDTO pageParamBaseDTO) {
        if (!pageParamBaseDTO.pageSizeCheck()) {
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.RMSException.page.pageSizeParamError");
        }
        if (null == pageParamBaseDTO.getStartTime()) {
            pageParamBaseDTO.setStartTime(LocalDateTime.now().plusDays(-30));
        }
        if (null == pageParamBaseDTO.getEndTime()) {
            pageParamBaseDTO.setEndTime(LocalDateTime.now().plusDays(1));
        }
        Pageable pageable = PageRequest.of(pageParamBaseDTO.getCurrent() - 1, pageParamBaseDTO.getSize());
        Query query = new Query();
        //动态拼接查询条件
        if (!StringUtils.isEmpty(pageParamBaseDTO.getOperator())){
//            Pattern pattern = Pattern.compile("^.*" + pageParamBaseDTO.getOperator() + ".*$", Pattern.CASE_INSENSITIVE);
//            query.addCriteria(Criteria.where("operator").regex(pattern));
            query.addCriteria(Criteria.where("operator").is(pageParamBaseDTO.getOperator()));
        }
        if (!StringUtils.isEmpty(pageParamBaseDTO.getCode())){
            query.addCriteria(Criteria.where("code").is(pageParamBaseDTO.getCode()));
        }
        if (pageParamBaseDTO.getStartTime() != null){
            query.addCriteria(Criteria.where("logTime").gte(pageParamBaseDTO.getStartTime()).lte(pageParamBaseDTO.getEndTime()));
        } else {
            query.addCriteria(Criteria.where("logTime").lte(pageParamBaseDTO.getStartTime()));
        }
        //计算总数
        Long total = mongoTemplate.count(query, LAreaLog.class);

        //查询结果集
        List<LAreaLog> lAreaLogList = mongoTemplate.find(query.with(pageable), LAreaLog.class);

        Integer totalPage;
        if (total % pageParamBaseDTO.getSize() == 0) {
            totalPage = total.intValue() / pageParamBaseDTO.getSize();
        } else {
            totalPage = total.intValue() / pageParamBaseDTO.getSize() + 1;
        }


//        Page<LAreaLog> pageLAreaLog = lAreaLogRepository.findAllBysiteIdAndLogTimeBetween(siteId, pageParamBaseDTO.getStartTime(),pageParamBaseDTO.getEndTime() , pageable);
//        Page<LAreaLog> pageLAreaLog = lAreaLogRepository.findAllBysiteIdAndOperatorAndCodeAndLogTimeBetween(siteId,
//                pageParamBaseDTO.getOperator(), pageParamBaseDTO.getCode(),pageParamBaseDTO.getStartTime(),pageParamBaseDTO.getEndTime() , pageable);

        PageResponseDTO<LAreaLog> pageResponseData = new PageResponseDTO<>();
//        pageResponseData.setContent(pageLAreaLog.getContent(), pageParamBaseDTO.getCurrent(), pageLAreaLog.getSize(), Long.valueOf(pageLAreaLog.getTotalElements()).intValue(), pageLAreaLog.getTotalPages());
        pageResponseData.setContent(lAreaLogList, pageParamBaseDTO.getCurrent(), pageable.getPageSize(), total.intValue(), totalPage);
        return pageResponseData;
    }

    /**
     * 查询地图的紧区域止配置信息
     * @param mapId
     * @return
     */
    public List<LArea> getLAreas(String mapId) {
        return lAreaRepository.findAllByMapId(mapId);
    }

//    /**
//     * 查询服务器切换历史
//     */
//    public List<HaServerChange> getHaServerChange() {
//        Criteria criteria = new Criteria();
//        Query query = Query.query(criteria);
//        query.skip(0).limit(100).with(Sort.by(Sort.Direction.DESC, "lockTime"));
//        List<HaServerChange> haServerChanges = mongoTemplate.find(query, HaServerChange.class);
//        return haServerChanges;
//    }

    /**
     * 内存区域配置信息
     *
     * @param siteId
     * @return
     */
    public List<LArea> getActiveLAreasByType(Integer siteId, EStopType lAreaType) {

        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, LArea> lAreaMap = commonSiteMemory.getLAreaMap();
        if (null != lAreaMap && null != lAreaMap.values()) {
            if (null == lAreaType) {
                return lAreaMap.values().stream().filter(lArea -> lArea.isActivated()).collect(Collectors.toList());
            } else {
                List<LArea> lAreas = lAreaMap.values().stream().filter(
                        lArea -> lAreaType.equals(lArea.getAreaType()) && lArea.isActivated()).collect(Collectors.toList());
                return lAreas;
            }
        } else {
            return null;
        }
    }

    /**
     * 内存区域配置信息
     *
     * @param siteId
     * @return
     */
    public List<LArea> getActiveLAreas(Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, LArea> lAreaMap = commonSiteMemory.getLAreaMap();
        if (null != lAreaMap) {
            return lAreaMap.values().stream().filter(lArea -> lArea.isActivated()).collect(Collectors.toList());
        } else {
            return null;
        }
    }

    /**
     * 内存区域配置信息
     *
     * @param siteId
     * @param code
     * @return
     */
    public LArea getActiveLAreasByCode(Integer siteId, String code) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, LArea> lAreaMap = commonSiteMemory.getLAreaMap();
        if (null != lAreaMap) {
            return lAreaMap.get(code);
        } else {
            return null;
        }
    }

    /**
     * 保存区域配置信息
     *
     * @param lArea
     * @return
     */
    public LArea saveLArea(LArea lArea) {
        lArea = lAreaRepository.save(lArea);
        if (null != lArea.getSiteId()) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(lArea.getSiteId());
            if (null != commonSiteMemory) {
                if (lArea.isActivated()) {
                    if (EStopType.Area.equals(lArea.getAreaType())) {
                        lArea.setAreaLocationIds(getLAreaCellIds(lArea.getSiteId(), lArea));
                    }
                    commonSiteMemory.saveLArea(lArea.getCode(), lArea);
                } else {
                    commonSiteMemory.removeLArea(lArea.getCode());
                }
            }
        }
        return lArea;
    }

    /**
     * 获取区域区域影响的CellId
     *
     * @param siteId
     * @param lArea
     * @return
     */
    private List<String> getLAreaCellIds(Integer siteId, LArea lArea) {
        
        if (null != siteId && null != lArea && EStopType.Area.equals(lArea.getAreaType())) {

            List<String> cellIdInLAreaList = new ArrayList<>();
            Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
            // 获取中心点的XY 左上角
            int x = lArea.getX();
            int y = lArea.getY();
            if (null != lArea.getAreaCode()) {
                // 长度宽度不为空，按照矩形计算影响到的点位
                if (null != lArea.getXlength() && null != lArea.getYlength()) {
                    //计算矩形横坐标的最小最大值
//                    int minX = x - lArea.getXlength()/2 - lAreaDistance;
//                    int maxX = x + lArea.getXlength()/2 + lAreaDistance;
                    int minX = x;
                    int maxX = x + lArea.getXlength();
                    //计算矩形纵坐标的最小最大值
//                    int minY = y - lArea.getYlength()/2 - lAreaDistance;
//                    int maxY = y + lArea.getYlength()/2 + lAreaDistance;
                    int minY = y - lArea.getYlength();
                    int maxY = y;
                    if (null != layout.getSysCellMap()) {
                        for (Map.Entry<String, SysCell> entry : layout.getSysCellMap().entrySet()) {
                            if (null != entry) {
                                SysCell cell = entry.getValue();
                                if (null != cell && cell.getAreaCode().equals(lArea.getAreaCode())) {
                                    if (cell.getX().intValue() < minX || cell.getX().intValue() > maxX) {
                                        continue;
                                    }
                                    if (cell.getY().intValue() < minY || cell.getY().intValue() > maxY) {
                                        continue;
                                    }
                                    cellIdInLAreaList.add(cell.getLocationId());
                                }
                            }
                        }
                    }
                }
                // 半径不为空，按照圆形计算影响到的点位
                if (null != lArea.getR()) {
                    int safeDistance = lArea.getR();
                    for (Map.Entry<String, SysCell> entry : layout.getSysCellMap().entrySet()) {
                        if (null != entry) {
                            SysCell cell = entry.getValue();
                            if (null != cell && null != cell.getX() && null != cell.getY() && cell.getAreaCode().equals(lArea.getAreaCode())) {
                                double xSide =  Double.valueOf(cell.getX() -x);
                                double ySide =  Double.valueOf(cell.getY() -y);
                                int distance = Double.valueOf(Math.sqrt(Math.pow(xSide, 2) + Math.pow(ySide, 2))).intValue();
                                if (distance >= safeDistance) {
                                    cellIdInLAreaList.add(cell.getLocationId());
                                }
                            }
                        }
                    }
                }
            }
            return cellIdInLAreaList;
        }
        return null;
    }

    /**
     * 批量保存区域配置信息
     *
     * @param lAreas
     * @return
     */
    public List<LArea> saveLAreaList(List<LArea> lAreas) {
        if (CollectionUtils.isNotEmpty(lAreas)) {
            lAreas = lAreaRepository.saveAll(lAreas);
            for (LArea lArea : lAreas) {
                if (null != lArea.getSiteId()) {
                    CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(lArea.getSiteId());
                    if (null != commonSiteMemory) {
                        if (lArea.isActivated()) {
                            commonSiteMemory.saveLArea(lArea.getCode(), lArea);
                        } else {
                            commonSiteMemory.removeLArea(lArea.getCode());
                        }
                    }
                }
            }
        }
        return lAreas;
    }

    /**
     * 地图保存区域配置信息
     *
     * @param siteId
     * @param mapId
     * @param lAreas
     */
    public void saveMapLArea(Integer siteId, String mapId, List<LArea> lAreas, boolean isActiveMap) {
        if (CollectionUtils.isNotEmpty(lAreas)) {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            if (null != commonSiteMemory) {
                List<String> codes = new ArrayList<>();
                for (LArea lArea : lAreas) {
                    lArea.setSiteId(siteId);
                    lArea.setMapId(mapId);
                    codes.add(lArea.getCode());
                    LArea memoryLArea = commonSiteMemory.getLArea(lArea.getCode());
                    if (null != memoryLArea) {
                        lArea.setActivated(memoryLArea.isActivated());
                    }
                    lArea.setSendMsg(false);
                    lArea.setAreaLocationIds(getLAreaCellIds(siteId, lArea));
                    if (isActiveMap) {
                        commonSiteMemory.saveLArea(lArea.getCode(), lArea);
                    } else  {
                        commonSiteMemory.removeLArea(lArea.getCode());
                    }
                    lAreaRepository.save(lArea);
                }
                Map<String, LArea>  lAreaMap = commonSiteMemory.getLAreaMap();
                if (null != lAreaMap) {
                    List<String> fixedCodes = new ArrayList<>();
                    for (LArea e: lAreaMap.values()) {
                        if (null != e && null != e.getIsFixed() && e.getIsFixed() && !codes.contains(e.getCode())) {
                            fixedCodes.add(e.getCode());
                        }
                        if (!mapId.equals(e.getMapId())) {
                            commonSiteMemory.removeLArea(e.getCode());
                        }
                    }
                    for (String removeCode : fixedCodes) {
                        commonSiteMemory.removeLArea(removeCode);
                    }
                }
                List<LArea> lAreaList = lAreaRepository.findAllByMapId(mapId);
                if (CollectionUtils.isNotEmpty(lAreaList)) {
                    List<String> fixedCodes = new ArrayList<>();
                    for (LArea dbLArea: lAreaList) {
                        if (null != dbLArea && null != dbLArea.getIsFixed() && dbLArea.getIsFixed() && !codes.contains(dbLArea.getCode())) {
                            fixedCodes.add(dbLArea.getCode());
                        }
                    }
                    for (String removeCode : fixedCodes) {
                        removeLArea(siteId,  removeCode);
                    }
                }
            }
        } else {
            List<LArea> lAreaList = lAreaRepository.findAllByMapId(mapId);
            if (CollectionUtils.isNotEmpty(lAreaList)) {
                List<String> fixedCodes = new ArrayList<>();
                for (LArea dbLArea: lAreaList) {
                    removeLArea(siteId,  dbLArea.getCode());
                }
            }
        }
    }

    /**
     * 根据code获取区域配置信息
     *
     * @param code
     * @return
     */
    public LArea getLAreaByCode(String code) {
        Optional<LArea> lArea = lAreaRepository.findById(code);
        return lArea.orElse(null);
    }

    /**
     * 删除区域配置信息
     *
     * @param siteId
     * @param lAreaCode
     * @return
     */
    public void removeLArea(Integer siteId, String lAreaCode) {

        lAreaRepository.deleteById(lAreaCode);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        commonSiteMemory.removeLArea(lAreaCode);
    }
    
}
