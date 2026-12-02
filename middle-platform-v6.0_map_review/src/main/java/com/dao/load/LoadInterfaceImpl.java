package com.dao.load;

import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.entity.geometry.Dimension;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.load.LoadType;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class LoadInterfaceImpl implements LoadInterface{

    private RMSLogService rmsLogService;

    @Autowired
    private void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    protected LoadTypeRepository loadTypeRepository;

    @Autowired
    protected LoadSpecificationRepository loadSpecificationRepository;

    @Autowired
    protected LoadRepository loadRepository;

    @Override
    public LoadType saveLoadType(LoadType loadType) {
        return loadTypeRepository.save(loadType);
    }

    @Override
    public void deleteLoadType(LoadType loadType) {
        loadTypeRepository.delete(loadType);
    }

    @Override
    public LoadSpecification saveLoadSpecification(Integer sitId,Object obj) {
        LoadSpecification loadSpecification = Util.GSON.fromJson(Util.GSON.toJson(obj),LoadSpecification.class);
        loadSpecification.setSiteId(sitId);
        Dimension dimension = loadSpecification.getDimension();
        if (dimension == null) {
            dimension = new Dimension();
        }
        int height = loadSpecification.getHeight();
        int width = loadSpecification.getWidth();
        int length = loadSpecification.getLength();
        if (length > 0 && width > 0) {
            //宽取整/2 前后 代表中心点到货架一边的长度
            double frontDouble = Math.floor(width / 10);
            int front = ((int) frontDouble + 1) * 10 / 2;
            //长取整/2 左右
            double leftDouble = Math.floor(length / 10);
            int left = ((int) leftDouble + 1) * 10 / 2;
            //长宽取对角线开根号算 直径
            double diameter = Math.sqrt(front * 2 * front * 2 + left * 2 * left * 2);
            //向上取整算 旋转半径
            double diameterDouble = Math.floor(diameter / 10) + 1;
            int radius = (int) diameterDouble * 10 / 2;
            if (null != loadSpecification.getRadius() && loadSpecification.getRadius().intValue() > 0) {
                radius = loadSpecification.getRadius();
            }
            dimension.setRadius(radius);
            dimension.setFront(front);
            dimension.setRear(front);
            dimension.setLeft(left);
            dimension.setRight(left);
            dimension.setHeight(height);
            loadSpecification.setDimension(dimension);
        } else {
            throw new RMSException(ResultCode.FAILED.getCode(), "载具规格长宽不能为0!");
        }
        return loadSpecificationRepository.save(loadSpecification);
    }

    @Override
    public void deleteLoadSpecification(List<String> ids) {
        loadSpecificationRepository.deleteByIdIn(ids);
    }

    @Override
    public List<Load> saveLoads(List<Load> loadList) {
        return loadRepository.saveAll(loadList);
    }

    @Override
    public void deleteLoadById(List<String> ids) {
        loadRepository.deleteByIdIn(ids);
    }
}
