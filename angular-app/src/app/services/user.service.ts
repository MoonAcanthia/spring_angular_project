import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { LoginRequest } from '../models/login-request';

@Injectable({
  providedIn: 'root'
})
export class UserService
{
  private apiUrl = '/api';

  constructor(private http: HttpClient) {}

  //register
  doRegister(request: LoginRequest):Observable<void>
  {
    return this.http.post<void>(`${this.apiUrl}/register`,request);
  }

  //auth
  doAuth(token: string)
  {
    return this.http.post<void>(`${this.apiUrl}/auth`,token);
  }

  //login
  doLogin(request: LoginRequest):Observable<void>
  {
    return this.http.post<void>(`${this.apiUrl}/login`,request);
  }

  //logout
  doLogout():Observable<void>
  {
    return this.http.post<void>(`${this.apiUrl}/logout`,null);
  }

  //remind_password
  doRemind_Password(email: string)
  {
    return this.http.post<void>(`${this.apiUrl}/password`,email);
  }

  //reset_password
  doReset_Password(password_token:String, password:String):Observable<void>
  {
    return this.http.post<void>(`${this.apiUrl}/password_reset`,[password_token,password]);
  }

  //me
  doGet_Me()
  {
    return this.http.get<{ username: string; role: string }>(`${this.apiUrl}/me`);
  }

  //get_users
  doGet_Users()
  {
    return this.http.get<Array<JSON>>(`${this.apiUrl}/getUsers`);
  }
}
