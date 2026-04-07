package com.aichat.repository;

import com.aichat.entity.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends MongoRepository<Message, String> {

    // Fetch full conversation between two users ordered by timestamp ASC
    @Query(value = "{ $or: [ { 'sender': ?0, 'receiver': ?1 }, { 'sender': ?1, 'receiver': ?0 } ] }",
           sort  = "{ 'timestamp': 1 }")
    List<Message> findConversation(String user1, String user2);

    // Paginated conversation ordered by timestamp DESC
    @Query(value = "{ $or: [ { 'sender': ?0, 'receiver': ?1 }, { 'sender': ?1, 'receiver': ?0 } ] }",
           sort  = "{ 'timestamp': -1 }")
    List<Message> findConversationPaginated(String user1, String user2, Pageable pageable);
}
