import { Component, OnInit } from '@angular/core';
import { ReactiveFormsModule } from '@angular/forms';
import { UserService } from '../../services/user.service';
import { Router} from '@angular/router';

@Component({
  selector: 'app-auth',
  imports: [ReactiveFormsModule],
  templateUrl: './auth.html',
  styleUrl: './auth.css'
})
export class Auth implements OnInit
{
  status: 'pending' | 'ok' | 'expired' = 'pending';

  constructor(private userService: UserService, private router: Router){}
  ngOnInit(): void
  {
    const result: string[] = window.location.href.split("auth_token=");
    this.userService.doAuth(result[1]).subscribe({
      next: () => this.status = 'ok',
      error: () => this.status = 'expired'
    });
  }
  redirect()
  {
    this.router.navigate(['/login']);
  }
}

