package com.main.repositories;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.main.entities.Users;

@Repository
public interface UserRepository 
{
    void addUserWithEmailAuth(String username, String password, String token);
    void refreshEmailAuth(Users user, String token);
    Users emailAuth(String token);
    void updateUserAuth(int id);
    void savePasswordRemind(Users user, String token);
    boolean updatePassword(String password_token,String password);
    List<Users> getAllUsers();
    Users getUserByName(String username);
}
