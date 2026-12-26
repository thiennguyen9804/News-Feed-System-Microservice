package com.example.fanout_service.graph;

import org.junit.jupiter.api.Test;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Result;
import org.neo4j.driver.Session;
import org.neo4j.driver.TransactionContext;
import org.neo4j.driver.TransactionCallback;
import org.neo4j.driver.Values;
import org.neo4j.driver.Value;

import java.util.function.Function;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class Neo4jSocialGraphReaderTest {
    @Test
    void countAtThresholdIsCelebrityAndUsesIncomingDirection() {
        Driver driver = mock(Driver.class);
        Session session = mock(Session.class);
        TransactionContext transaction = mock(TransactionContext.class);
        Result result = mock(Result.class);
        Record record = mock(Record.class);
        Value value = Values.value(10000);

        when(driver.session()).thenReturn(session);
        when(session.executeRead(any())).thenAnswer(invocation -> {
            TransactionCallback<Long> work =
                    invocation.getArgument(0);
            return work.execute(transaction);
        });
        when(transaction.run(eq("""
                    MATCH (:User {id: $authorId})<-[:FOLLOWS]-(:User)
                    RETURN count(*) AS followerCount
                    """), anyMap())).thenReturn(result);
        when(result.single()).thenReturn(record);
        when(record.get("followerCount")).thenReturn(value);

        assertTrue(new Neo4jSocialGraphReader(driver, 10000).isCelebrity("author"));
    }

    @Test
    void ordinaryAuthorReturnsFollowerIds() {
        Driver driver = mock(Driver.class);
        Session session = mock(Session.class);
        TransactionContext transaction = mock(TransactionContext.class);
        Result result = mock(Result.class);

        when(driver.session()).thenReturn(session);
        when(session.executeRead(any())).thenAnswer(invocation -> {
            TransactionCallback<List<String>> work =
                    invocation.getArgument(0);
            return work.execute(transaction);
        });
        when(transaction.run(eq("""
                    MATCH (follower:User)-[:FOLLOWS]->(:User {id: $authorId})
                    RETURN follower.id AS followerId
                    """), anyMap())).thenReturn(result);
        Record record = mock(Record.class);
        when(record.get("followerId")).thenReturn(Values.value("follower-1"));
        when(result.list(any())).thenAnswer(invocation -> {
            Function<Record, String> mapper = invocation.getArgument(0);
            return List.of(mapper.apply(record));
        });

        assertEquals(
                List.of("follower-1"),
                new Neo4jSocialGraphReader(driver, 10000).getFollowerIds("author")
        );
    }
}
