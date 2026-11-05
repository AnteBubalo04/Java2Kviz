package hr.algebra.kviz.model;

public enum GameMoveTag {
    GAME_MOVE("GameMove"), PLAYER("Player"), QUESTION_INDEX("QuestionIndex"),
    QUESTION("Question"), ANSWER("Answer"), CORRECT("Correct"), POINTS("Points");

    private String tagName;

    GameMoveTag(String tagName) {
        this.tagName = tagName;
    }

    public String getTagName() {
        return tagName;
    }
}
