package com.dao.sso.controller;


import com.baomidou.framework.controller.SuperController;
import com.dao.common.SpringDataPageable;
import com.dao.common.dto.PageResponseDTO;
import com.dao.sso.constant.MessageConstant;
import com.dao.sso.constant.StatusConstant;
import com.dao.dto.base.ResultDTO;
import com.dao.util.PropertyUtil;
import org.springframework.data.domain.Page;


/**
 * 基础控制器
 * 
 * @author wangrifeng
 */
public class BaseController<T> extends SuperController{

    private static final String SIZE = "size";

    private static final String CURRENT = "current";


    protected SpringDataPageable getPageable()
    {
        SpringDataPageable springDataPageable = new SpringDataPageable();
        if (request.getParameter(SIZE) != null)
        {
            springDataPageable.setPageSize(Integer.parseInt(request.getParameter(SIZE)));
        }
        if (request.getParameter(CURRENT) != null)
        {
            springDataPageable.setPageNumber(Integer.parseInt(request.getParameter(CURRENT)));
        }
        return springDataPageable;
    }

    protected ResultDTO successResult()
    {
        return new ResultDTO(StatusConstant.SUCCESS, PropertyUtil.getMessage(MessageConstant.SUCCESS));
    }

    protected ResultDTO failedResult()
    {
        return new ResultDTO(StatusConstant.FAILED, PropertyUtil.getMessage(MessageConstant.FAILED));
    }

    protected PageResponseDTO<T> getPageObject(SpringDataPageable pageable, Page<T> page){
        PageResponseDTO <T> pageResponseDTO = new PageResponseDTO<>();
//        PageDTO pageDTO = new PageDTO();
//        pageResponseDTO.setList(page.getContent());
//        pageDTO.setCurrent(pageable.getPageNumber());
//        pageDTO.setSize(pageable.getPageSize());
//        pageDTO.setTotalElements(page.getTotalElements());
//        pageDTO.setTotalPages(page.getTotalPages());
//        pageResponseDTO.setPage(pageDTO);
        pageResponseDTO.setContent(page.getContent(), pageable.getPageNumber(), pageable.getPageSize(), (int) page.getTotalElements(), page.getTotalPages());
        return pageResponseDTO;

    }

}
