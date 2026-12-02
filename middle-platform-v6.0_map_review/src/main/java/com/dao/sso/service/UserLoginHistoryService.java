package com.dao.sso.service;

import com.dao.common.SpringDataPageable;
import com.dao.common.dto.PageResponseDTO;
import com.dao.sso.dto.request.UserLoginHistoryRequestDTO;
import com.dao.sso.entity.User;
import com.dao.sso.entity.UserLoginHistory;
import com.dao.sso.entity.UserType;
import com.dao.sso.repository.UserLoginHistoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

/**
 * @author altian
 * @date 2020-08-06 20:41
 */
@Service("UserLoginHistoryService")
public class UserLoginHistoryService {

    @Autowired
    UserLoginHistoryRepository userLoginHistoryRepository;

    @Autowired
    MongoTemplate template;

    @Autowired
    UserService userService;

    /**
     * 根据用户名查询用户
     *
     * @return
     */
    public PageResponseDTO<UserLoginHistory> findHistory(UserLoginHistoryRequestDTO userLoginHistoryRequestDTO) {

        Criteria criteria = new Criteria();
        Query query = new Query();
        //Sort sort = new Sort();
        Sort sort = Sort.by(Sort.Direction.DESC, "operationTime");
        query.with(sort);
        if(!StringUtils.isEmpty(userLoginHistoryRequestDTO.getUsername())){
            criteria.and("username").is(userLoginHistoryRequestDTO.getUsername());
        }else{
            List<User> users = userService.queryAllUser();
            List<String> usernames =users.stream().map(User::getUsername).collect(Collectors.toList());
            criteria.and("username").in(usernames);
        }
        if(!StringUtils.isEmpty(userLoginHistoryRequestDTO.getType())){
            criteria.and("type").is(userLoginHistoryRequestDTO.getType());
        }
        if (userLoginHistoryRequestDTO.getStartTime() != null && userLoginHistoryRequestDTO.getEndTime() != null) {
            criteria.and("operationTime").gte(userLoginHistoryRequestDTO.getStartTime()).lte(userLoginHistoryRequestDTO.getEndTime());
        }else if(userLoginHistoryRequestDTO.getStartTime() != null){
            criteria.and("operationTime").gte(userLoginHistoryRequestDTO.getStartTime());
        }else if (userLoginHistoryRequestDTO.getEndTime() != null) {
            criteria.and("operationTime").lte(userLoginHistoryRequestDTO.getEndTime());
        }
        query.addCriteria(criteria);
        Long total = template.count(query, UserLoginHistory.class);
        Integer totalPage;
        if (total % userLoginHistoryRequestDTO.getSize() == 0) {
            totalPage = total.intValue() / userLoginHistoryRequestDTO.getSize();
        } else {
            totalPage = total.intValue() / userLoginHistoryRequestDTO.getSize() + 1;
        }
        SpringDataPageable pageable = new SpringDataPageable();
        //开始页
        pageable.setPageNumber(userLoginHistoryRequestDTO.getCurrent());
        //每页条数
        pageable.setPageSize(userLoginHistoryRequestDTO.getSize());
        pageable.setSort(sort);
        List<UserLoginHistory> list = template.find(query.with(pageable),UserLoginHistory.class);
        PageResponseDTO<UserLoginHistory> pageResponseData = new PageResponseDTO<>();
        pageResponseData.setContent(list, userLoginHistoryRequestDTO.getCurrent(), userLoginHistoryRequestDTO.getSize(), total.intValue(), totalPage);
        return pageResponseData;
    }


    /**
     * 保存用户登录，登出信息
     *
     * @param username
     * @param type
     * @param comment
     * @return
     */
    public UserLoginHistory saveUserLoginHistory(String username, String type, String comment) {
        User user = userService.findByUsername(username);
        if(user == null || user.getUserType() == null || user.getUserType().equals(UserType.APP)){
            return null;
        }
        UserLoginHistory userLoginHistory = new UserLoginHistory();
        userLoginHistory.setUsername(username);
        userLoginHistory.setType(type);
        userLoginHistory.setComment(comment);
        //userLoginHistory.setOperationTime(DateUtil.format(new Date()));
        return userLoginHistoryRepository.save(userLoginHistory);
    }

}
