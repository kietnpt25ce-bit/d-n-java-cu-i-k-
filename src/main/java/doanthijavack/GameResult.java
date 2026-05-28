package doanthijavack;

import javax.persistence.*;

@Entity
@Table(name = "game_results")
public class GameResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private int id;

    @Column(name = "player_name", length = 50)
    private String playerName;

    @Column(name = "level_name", length = 50)
    private String levelName;

    @Column(name = "time_spent")
    private int timeSpent;

    @Column(name = "status", length = 20)
    private String status;

    public GameResult() {}

    public GameResult(String playerName, String levelName, int timeSpent, String status) {
        this.playerName = playerName;
        this.levelName = levelName;
        this.timeSpent = timeSpent;
        this.status = status;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getPlayerName() { return playerName; }
    public void setPlayerName(String playerName) { this.playerName = playerName; }

    public String getLevelName() { return levelName; }
    public void setLevelName(String levelName) { this.levelName = levelName; }

    public int getTimeSpent() { return timeSpent; }
    public void setTimeSpent(int timeSpent) { this.timeSpent = timeSpent; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}