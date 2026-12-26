package com.example.fanout_service.graph;

import com.example.fanout_service.ports.SocialGraphPort;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Session;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class Neo4jSocialGraphReader implements SocialGraphPort {
    private final Driver driver;
    private final long celebrityThreshold;

    public Neo4jSocialGraphReader(
            Driver driver,
            @Value("${newsfeed.fanout.celebrity-threshold:10000}") long celebrityThreshold
    ) {
        this.driver = driver;
        this.celebrityThreshold = celebrityThreshold;
    }

    @Override
    public boolean isCelebrity(String authorId) {
        long count;
        try (Session session = driver.session()) {
            count = session.executeRead(transaction -> transaction.run(
                    """
                    MATCH (:User {id: $authorId})<-[:FOLLOWS]-(:User)
                    RETURN count(*) AS followerCount
                    """,
                    Map.of("authorId", authorId)
            ).single().get("followerCount").asLong());
        }
        return count >= celebrityThreshold;
    }

    @Override
    public List<String> getFollowerIds(String authorId) {
        try (Session session = driver.session()) {
            return session.executeRead(transaction -> transaction.run(
                    """
                    MATCH (follower:User)-[:FOLLOWS]->(:User {id: $authorId})
                    RETURN follower.id AS followerId
                    """,
                    Map.of("authorId", authorId)
            ).list(record -> record.get("followerId").asString()));
        }
    }
}
