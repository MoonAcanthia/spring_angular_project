import { Component } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { LoginRequest } from '../../models/login-request';
import { UserService } from '../../services/user.service';
import { Router } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule],
  templateUrl: './login.html',
  styleUrl: './login.css'
})
export class Login 
{
  showPassword = false;
  
  constructor(private userService: UserService, private router:Router){}
  error=0;
  userForm :FormGroup = new FormGroup
  ({

    username: new FormControl(''),
    password: new FormControl('')

  });

  request: LoginRequest= new LoginRequest;

  doLogin()
  {
    const formValue= this.userForm.value;
    
    if(formValue.username=='')
    {
      const element=document.querySelector<HTMLElement>('.mt-1');
      if(element)
      {
        element.style.setProperty("--c", "red");
      }
      return
    }
    else if(formValue.password=='')
    {
      const element=document.querySelector<HTMLElement>('.mt-2');
      if(element)
      {
        element.style.setProperty("--c", "red");
      }
      return
    }
    this.request.username= formValue.username;
    this.request.password= formValue.password;

    this.userService.doLogin(this.request).subscribe
    ({
      next:() =>
      {
        this.error=0;
        // TODO: usunac przed wdrozeniem - logowanie loginu i hasla w konsoli
        console.log(this.request.username);
        console.log(this.request.password);
        this.router.navigate(['/main-page']);
      }, error:(err: HttpErrorResponse) =>
      {
        this.error = err.status === 403 ? 2 : 1;
        console.log("Error Received Response: "+err);
        // TODO: usunac przed wdrozeniem - logowanie loginu i hasla w konsoli
        console.log(formValue.username);
        console.log(formValue.password);
        
      }
    })
  }
}
