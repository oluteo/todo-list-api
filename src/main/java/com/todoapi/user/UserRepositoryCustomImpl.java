package com.todoapi.user;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.result.UpdateResult;
import com.todoapi.auth.RefreshSession;
import com.todoapi.todo.Todo;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.bson.Document;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

class UserRepositoryCustomImpl implements UserRepositoryCustom {

    private final MongoOperations mongo;

    UserRepositoryCustomImpl(MongoOperations mongo) {
        this.mongo = mongo;
    }

    @Override
    public Optional<Long> findTodoOwner(long todoId) {
        Query query = Query.query(Criteria.where("todos.todoId").is(todoId));
        query.fields().include("_id");
        return Optional.ofNullable(mongo.findOne(query, User.class)).map(User::getId);
    }

    @Override
    public Optional<Todo> findTodo(long userId, long todoId) {
        Document match =
                mongo.execute(
                        User.class,
                        collection ->
                                collection
                                        .find(
                                                Filters.and(
                                                        Filters.eq("_id", userId),
                                                        Filters.eq("todos.todoId", todoId)))
                                        .projection(
                                                Projections.elemMatch(
                                                        "todos", Filters.eq("todoId", todoId)))
                                        .first());
        return Optional.ofNullable(match)
                .map(doc -> mongo.getConverter().read(User.class, doc))
                .flatMap(user -> user.getTodos().stream().findFirst());
    }

    @Override
    public boolean insertTodo(long userId, Todo todo, int maxTodos) {
        // The array has room for one more to-do while its last allowed slot is empty.
        Document filter =
                new Document("_id", userId)
                        .append("todos." + (maxTodos - 1), new Document("$exists", false));
        Document update = new Document("$push", new Document("todos", todoDocument(todo)));
        return matched(write(filter, update));
    }

    @Override
    public boolean updateTodo(long userId, long expectedVersion, Todo todo) {
        Document filter =
                new Document("_id", userId)
                        .append(
                                "todos",
                                new Document(
                                        "$elemMatch",
                                        new Document("todoId", todo.getTodoId())
                                                .append("version", expectedVersion)));
        Document update =
                new Document(
                        "$set",
                        new Document("todos.$.title", todo.getTitle())
                                .append("todos.$.description", todo.getDescription())
                                .append("todos.$.completed", todo.isCompleted())
                                .append("todos.$.version", todo.getVersion())
                                .append("todos.$.updatedAt", Date.from(todo.getUpdatedAt())));
        return matched(write(filter, update));
    }

    @Override
    public boolean deleteTodo(long userId, long todoId) {
        Document filter = new Document("_id", userId).append("todos.todoId", todoId);
        Document update =
                new Document("$pull", new Document("todos", new Document("todoId", todoId)));
        return matched(write(filter, update));
    }

    @Override
    public Page<Todo> searchTodos(
            long userId, Boolean completed, String titleContains, Pageable pageable) {
        List<Document> matching = new ArrayList<>();
        matching.add(new Document("$match", new Document("_id", userId)));
        matching.add(new Document("$unwind", "$todos"));
        matching.add(new Document("$replaceRoot", new Document("newRoot", "$todos")));
        Document filter = new Document();
        if (completed != null) {
            filter.append("completed", completed);
        }
        if (titleContains != null) {
            // Quoting makes characters such as % and . match literally.
            filter.append(
                    "title",
                    new Document("$regex", Pattern.quote(titleContains)).append("$options", "i"));
        }
        if (!filter.isEmpty()) {
            matching.add(new Document("$match", filter));
        }

        List<Document> countStages = new ArrayList<>(matching);
        countStages.add(new Document("$count", "total"));
        long total =
                run(countStages).stream()
                        .findFirst()
                        .map(counted -> ((Number) counted.get("total")).longValue())
                        .orElse(0L);

        List<Document> pageStages = new ArrayList<>(matching);
        if (pageable.getSort().isSorted()) {
            pageStages.add(new Document("$sort", sortSpec(pageable.getSort())));
        }
        pageStages.add(new Document("$skip", pageable.getOffset()));
        pageStages.add(new Document("$limit", pageable.getPageSize()));
        List<Todo> content =
                run(pageStages).stream()
                        .map(doc -> mongo.getConverter().read(Todo.class, doc))
                        .toList();
        return new PageImpl<>(content, pageable, total);
    }

    @Override
    public TodoCounts countTodos(long userId) {
        Query query = Query.query(Criteria.where("_id").is(userId));
        query.fields().include("todos.completed");
        User user = mongo.findOne(query, User.class);
        if (user == null) {
            return new TodoCounts(0, 0);
        }
        long completed = user.getTodos().stream().filter(Todo::isCompleted).count();
        return new TodoCounts(user.getTodos().size(), completed);
    }

    @Override
    public Optional<User> findSessionByTokenHash(String tokenHash) {
        Document match =
                mongo.execute(
                        User.class,
                        collection ->
                                collection
                                        .find(Filters.eq("sessions.tokenHash", tokenHash))
                                        .projection(
                                                Projections.elemMatch(
                                                        "sessions",
                                                        Filters.eq("tokenHash", tokenHash)))
                                        .first());
        return Optional.ofNullable(match).map(doc -> mongo.getConverter().read(User.class, doc));
    }

    @Override
    public boolean rotateSession(
            long userId,
            String presentedHash,
            RefreshSession replacement,
            Instant now,
            int maxSessions) {
        Date at = Date.from(now);
        Document filter =
                new Document("_id", userId)
                        .append(
                                "sessions",
                                new Document(
                                        "$elemMatch",
                                        new Document("tokenHash", presentedHash)
                                                .append("revokedAt", null)
                                                .append("expiresAt", new Document("$gt", at))));
        Document isPresented = new Document("$eq", List.of("$$s.tokenHash", presentedHash));
        Document revoked =
                new Document("$mergeObjects", List.of("$$s", new Document("revokedAt", at)));
        Document markRevoked =
                new Document(
                        "$map",
                        new Document("input", "$sessions")
                                .append("as", "s")
                                .append(
                                        "in",
                                        new Document(
                                                "$cond", List.of(isPresented, revoked, "$$s"))));
        return matched(
                writePipeline(
                        filter,
                        List.of(
                                new Document("$set", new Document("sessions", markRevoked)),
                                issueStage(replacement, at, maxSessions))));
    }

    @Override
    public void issueSession(long userId, RefreshSession session, Instant now, int maxSessions) {
        writePipeline(
                new Document("_id", userId),
                List.of(issueStage(session, Date.from(now), maxSessions)));
    }

    @Override
    public void revokeSession(String tokenHash, Instant now) {
        Date at = Date.from(now);
        Document filter =
                new Document(
                        "sessions",
                        new Document(
                                "$elemMatch",
                                new Document("tokenHash", tokenHash)
                                        .append("revokedAt", null)
                                        .append("expiresAt", new Document("$gt", at))));
        write(filter, new Document("$set", new Document("sessions.$.revokedAt", at)));
    }

    @Override
    public void revokeAllSessions(long userId, Instant now) {
        Document filter = new Document("_id", userId);
        Document update =
                new Document("$set", new Document("sessions.$[active].revokedAt", Date.from(now)));
        UpdateOptions options =
                new UpdateOptions().arrayFilters(List.of(new Document("active.revokedAt", null)));
        mongo.execute(User.class, collection -> collection.updateOne(filter, update, options));
    }

    // Drops expired sessions, appends the new one, and keeps only the newest maxSessions entries.
    private static Document issueStage(RefreshSession session, Date at, int maxSessions) {
        Document live =
                new Document(
                        "$filter",
                        new Document(
                                        "input",
                                        new Document("$ifNull", List.of("$sessions", List.of())))
                                .append("as", "s")
                                .append("cond", new Document("$gt", List.of("$$s.expiresAt", at))));
        Document appended =
                new Document("$concatArrays", List.of(live, List.of(sessionDocument(session))));
        return new Document(
                "$set",
                new Document("sessions", new Document("$slice", List.of(appended, -maxSessions))));
    }

    private UpdateResult write(Document filter, Document update) {
        return mongo.execute(User.class, collection -> collection.updateOne(filter, update));
    }

    private UpdateResult writePipeline(Document filter, List<Document> pipeline) {
        return mongo.execute(User.class, collection -> collection.updateOne(filter, pipeline));
    }

    private static boolean matched(UpdateResult result) {
        return result.getMatchedCount() == 1;
    }

    private List<Document> run(List<Document> stages) {
        return mongo.execute(
                User.class,
                collection -> collection.aggregate(stages).into(new ArrayList<Document>()));
    }

    private static Document sortSpec(Sort sort) {
        Document spec = new Document();
        for (Sort.Order order : sort) {
            // Todos store their numeric id as todoId, so the "id" sort key maps to that field.
            String field = order.getProperty().equals("id") ? "todoId" : order.getProperty();
            spec.append(field, order.isAscending() ? 1 : -1);
        }
        return spec;
    }

    private static Document todoDocument(Todo todo) {
        return new Document("todoId", todo.getTodoId())
                .append("title", todo.getTitle())
                .append("description", todo.getDescription())
                .append("completed", todo.isCompleted())
                .append("version", todo.getVersion())
                .append("createdAt", Date.from(todo.getCreatedAt()))
                .append("updatedAt", Date.from(todo.getUpdatedAt()));
    }

    private static Document sessionDocument(RefreshSession session) {
        return new Document("tokenHash", session.getTokenHash())
                .append("createdAt", Date.from(session.getCreatedAt()))
                .append("expiresAt", Date.from(session.getExpiresAt()))
                .append("revokedAt", null);
    }
}
