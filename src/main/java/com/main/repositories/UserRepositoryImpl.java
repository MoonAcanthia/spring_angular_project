package com.main.repositories;

import java.time.LocalDate;
import java.util.List;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.main.entities.CustomRowMapper;
import com.main.entities.Users;
import com.main.services.TokenHasher;

@Repository 
public class UserRepositoryImpl implements UserRepository
{
    private final JdbcTemplate jdbcTemplate;

    public UserRepositoryImpl(JdbcTemplate jdbcTemplate)
    {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void addUserWithEmailAuth(String username, String password, String token)
    {
        jdbcTemplate.update("INSERT INTO users (USERNAME,PASSWORD,ROLE,AUTHENTICATED) VALUES (?,?,?,?)",
                username, password, "user", false);
        int id = jdbcTemplate.queryForObject("SELECT ID FROM users WHERE USERNAME=?", Integer.class, username);
        jdbcTemplate.update("INSERT INTO register (ID,TOKEN,AUTH_START,CREATION_TIME) VALUES (?,?,?,?)",
                id, TokenHasher.sha256(token), System.currentTimeMillis(), LocalDate.now());
    }

    @Override
    @Transactional
    public void refreshEmailAuth(Users user, String token)
    {
        jdbcTemplate.update("DELETE FROM register WHERE ID=?", user.getId());
        jdbcTemplate.update("INSERT INTO register (ID,TOKEN,AUTH_START,CREATION_TIME) VALUES (?,?,?,?)",
                user.getId(), TokenHasher.sha256(token), System.currentTimeMillis(), LocalDate.now());
    }



    @Override
    public Users emailAuth(String auth_token)
    {
        long time=System.currentTimeMillis();
        String authQuery="SELECT * FROM users INNER JOIN register ON users.id=register.id WHERE token=? AND ?-AUTH_START<=900000 AND authenticated=0";
        try
        {
            Users token=jdbcTemplate.queryForObject(authQuery,new CustomRowMapper(),TokenHasher.sha256(auth_token),time);
            return token;
        }
        catch(EmptyResultDataAccessException e)
        {
           return null;
        }
    }

    @Override
    public void updateUserAuth(int id)
    {
        jdbcTemplate.update("UPDATE users SET AUTHENTICATED=1 WHERE id=?",id);
    }

    @Override
    @Transactional
    public void savePasswordRemind(Users user, String token)
    {
        jdbcTemplate.update("DELETE FROM password_remind WHERE ID=?", user.getId());
        jdbcTemplate.update("INSERT INTO password_remind (ID,TOKEN,PASSWORD_START) VALUES (?,?,?)",
                user.getId(), TokenHasher.sha256(token), System.currentTimeMillis());
    }

    @Override
    @Transactional
    public boolean updatePassword(String password_token,String password)
    {
       long time=System.currentTimeMillis();
       String findId="SELECT id from password_remind WHERE TOKEN=? AND ?-PASSWORD_START<=900000";
       try
       {
         int userId=jdbcTemplate.queryForObject(findId, Integer.class,TokenHasher.sha256(password_token),time);
         jdbcTemplate.update("UPDATE users SET PASSWORD=? WHERE id=?",password,userId);
         jdbcTemplate.update("DELETE FROM password_remind WHERE id=?",userId);
         return true;
       }
       catch(EmptyResultDataAccessException e)
       {
         return false;
       }
    }

    @Override
    public List<Users> getAllUsers()
    {
        String allQuery = "SELECT ID,USERNAME,ROLE,AUTHENTICATED FROM users"; //change without password
        List <Users> UserList=jdbcTemplate.query(allQuery,new CustomRowMapper());
        return UserList;
    }

    @Override
    public Users getUserByName(String name)
    {
        String idQuery = "SELECT * FROM users WHERE username=?";
        try
        {
            Users nameUser=jdbcTemplate.queryForObject(idQuery, new CustomRowMapper(),name);
            return nameUser;
        }
        catch(EmptyResultDataAccessException e)
        {
            return null;
        }
    }
}
