package com.dao.home;


import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

@Component
public interface HomePageRepository extends MongoRepository<HomePage, String> {
}
