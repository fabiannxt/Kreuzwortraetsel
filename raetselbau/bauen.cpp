// Baut Gitter per simulierter Abkuehlung. Zustand = Buchstabengitter, jede Folge ab 2 Buchstaben muss ein Wort sein.
// Aufruf: bauen schweden(0/1) breite hoehe startzahl sekunden < woerter ("WORT kosten")  -> Gitterzeilen, "." = leer
#include <bits/stdc++.h>
using namespace std; typedef unsigned long long U;
int W,H,sw; char g[16][16]; mt19937_64 rng;
unordered_map<U,float> dict; vector<string> byLen[14];
double P=1; double rnd(){return (rng()>>11)*(1.0/9007199254740992.0);} int ri(int n){return rng()%n;}
bool L(int r,int c){return r>=0&&c>=0&&r<H&&c<W&&g[r][c];}
double lineE(bool row,int i){ double e=0; int n=row?W:H; int k=0;
  while(k<n){ auto at=[&](int x){return row?g[i][x]:g[x][i];}; if(!at(k)){k++;continue;}
    int s=k; U h=0; while(k<n&&at(k)){h=h*32+(at(k)-'A'+1);k++;} int l=k-s;
    if(l<2) continue; auto it=l<=12?dict.find(h):dict.end();
    if(it==dict.end()) e+=P*(2+2.0*l); else { e+=it->second-(l>=5?0.15*(l-4):0);
      if(sw){ bool ok= row? (L(i,s-1)==0&&s>0)||(i>0&&!L(i-1,s)) : (s>0)||(i>0&&!L(s,i-1)); if(!ok)e+=P*4; } } }
  return e;}
double cellE(int r,int c){ if(g[r][c]){ bool a=L(r,c-1)||L(r,c+1),b=L(r-1,c)||L(r+1,c); return a&&b?0:(a||b?(sw?0.75:0.6):P*5); }
  if(sw){ bool u=(L(r,c+1)&&(L(r,c+2)||L(r+1,c+1)))||(L(r+1,c)&&(L(r+2,c)||L(r+1,c+1))); return u?1.15:3; }
  double e=1.5; if(r+1<H&&!g[r+1][c])e+=0.3; if(c+1<W&&!g[r][c+1])e+=0.3; return e;}
double le[2][16],ce[16][16];
double total(){double e=0;for(int i=0;i<H;i++)e+=le[1][i]=lineE(1,i);for(int i=0;i<W;i++)e+=le[0][i]=lineE(0,i);for(int r=0;r<H;r++)for(int c=0;c<W;c++)e+=ce[r][c]=cellE(r,c);return e;}
double teil(bool row,int i,int a,int b){ // neu rechnen, was sich durch Reihe i, Stellen a..b aendert
  double d=0;int m=row?H:W,n=row?W:H; auto ln=[&](bool x,int k){double v=lineE(x,k);d+=v-le[x][k];le[x][k]=v;};
  ln(row,i);if(sw&&i+1<m)ln(row,i+1); for(int k=max(0,a);k<=min(n-1,b+1);k++)ln(!row,k);
  for(int x=max(0,i-2);x<=min(m-1,i+2);x++)for(int k=max(0,a-2);k<=min(n-1,b+2);k++){int r=row?x:k,c=row?k:x;double v=cellE(r,c);d+=v-ce[r][c];ce[r][c]=v;}
  return d;}
double total0(){double e=0;for(int i=0;i<H;i++)e+=lineE(1,i);for(int i=0;i<W;i++)e+=lineE(0,i);for(int r=0;r<H;r++)for(int c=0;c<W;c++)e+=cellE(r,c);return e;}
bool valid(){ set<string> seen; for(int d=0;d<2;d++)for(int i=0;i<(d?W:H);i++){int n=d?H:W;string s;for(int k=0;k<=n;k++){char x=k<n?(d?g[k][i]:g[i][k]):0;if(x)s+=x;else{if(s.size()>1){U h=0;for(char y:s)h=h*32+(y-'A'+1);if(s.size()>12||!dict.count(h)||!seen.insert(s).second)return 0;}s="";}}}
  int cnt=0,rs=-1,cs=0;for(int r=0;r<H;r++)for(int c=0;c<W;c++)if(g[r][c]){cnt++;rs=r;cs=c;if(!L(r,c-1)&&!L(r,c+1)&&!L(r-1,c)&&!L(r+1,c))return 0;}
  vector<pair<int,int>>q{{rs,cs}};set<pair<int,int>>v{{rs,cs}};while(q.size()){auto[r,c]=q.back();q.pop_back();int D[]={0,1,0,-1,0};for(int k=0;k<4;k++){int a=r+D[k],b=c+D[k+1];if(L(a,b)&&v.insert({a,b}).second)q.push_back({a,b});}}
  return (int)v.size()==cnt;}
double extra(){ // doppelte Woerter und getrennte Teile
  U h[160];int n=0; for(int d=0;d<2;d++)for(int i=0;i<(d?W:H);i++){int m=d?H:W;U x=0;int l=0;for(int k=0;k<=m;k++){char y=k<m?(d?g[k][i]:g[i][k]):0;if(y){x=x*32+(y-'A'+1);l++;}else{if(l>1)h[n++]=x;x=0;l=0;}}}
  sort(h,h+n);int dup=0;for(int i=1;i<n;i++)dup+=h[i]==h[i-1];
  bool v[16][16]={};int comp=0;static int q[256];for(int r=0;r<H;r++)for(int c=0;c<W;c++)if(g[r][c]&&!v[r][c]){comp++;int k=0;q[k++]=r*16+c;v[r][c]=1;while(k){int z=q[--k],a=z/16,b=z%16;int D[]={0,1,0,-1,0};for(int j=0;j<4;j++){int y=a+D[j],x=b+D[j+1];if(L(y,x)&&!v[y][x]){v[y][x]=1;q[k++]=y*16+x;}}}}
  return P*(3*dup+3*max(0,comp-1));}
vector<U> bits[13][12][26];
int main(int n,char**a){ sw=atoi(a[1]);W=atoi(a[2]);H=atoi(a[3]);rng.seed(atoi(a[4]));double sec=atof(a[5]); auto en=[](const char*k,double d){char*v=getenv(k);return v?atof(v):d;};double pa=en("PA",.8),pb=en("PB",1.2),ta=en("TA",1),tb=en("TB",.25),zl=en("ZL",5);
  string w;float k;while(cin>>w>>k){U h=0;for(char y:w)h=h*32+(y-'A'+1);dict[h]=k;byLen[w.size()].push_back(w);}
  for(int l=3;l<=12;l++)for(int j=0;j<l;j++)for(int x=0;x<26;x++){auto&b=bits[l][j][x];b.assign((byLen[l].size()+63)/64+1,0);for(size_t q=0;q<byLen[l].size();q++)if(byLen[l][q][j]-'A'==x)b[q/64]|=1ULL<<(q%64);}
  auto t0=chrono::steady_clock::now();auto el=[&]{return chrono::duration<double>(chrono::steady_clock::now()-t0).count();};
  double best=1e9;char bg[16][16]={};double e=total();long it=0;int zy=max(1,(int)(sec/zl)),zn=0;double ex=0;double f=0;double lw[13];
  auto merken=[&]{double x=total();if(x<best-1e-9&&valid()){best=x;memcpy(bg,g,sizeof g);}};
  auto flicken=[&]{P=8;for(int k=0;k<12&&!valid();k++){double b=1e9;int br=0,bc=0;for(int r=0;r<H;r++)for(int c=0;c<W;c++)if(g[r][c]){char o=g[r][c];g[r][c]=0;double x=total()+extra();if(x<b){b=x;br=r;bc=c;}g[r][c]=o;}g[br][bc]=0;}};
  for(;;it++){ if(it%4096==0){f=el()/sec;if(f>=1)break;double al=f*zy;if((int)al!=zn){flicken();merken();zn=al;} f=al-(int)al;P=pa+(pb-pa)*f;e=total();} if(it%4096==0)ex=f>0.25?extra():0; double T=ta*pow(tb/ta,f);
    char old[16][16];double ole[2][16],oce[16][16];memcpy(old,g,sizeof g);memcpy(ole,le,sizeof le);memcpy(oce,ce,sizeof ce);int lo,hi;
    bool row=rng()&1;int n1=row?W:H,m=row?H:W; int len=min({3+(int)(-log(1-rnd())*2.2),12,n1}); if(byLen[len].empty())continue;
    int i=ri(m),s=ri(n1-len+1); auto at=[&](int x)->char&{return row?g[i][x]:g[x][i];};
    if(rnd()<0.08){ lo=hi=ri(n1);at(lo)=0; } else {
      auto&v=byLen[len]; int N=(v.size()+63)/64; vector<pair<int,int>> z;
      for(int j=0;j<len;j++){char o=at(s+j);bool cr=row?(L(i-1,s+j)||L(i+1,s+j)):(L(s+j,i-1)||L(s+j,i+1)); if(o&&cr)z.push_back({j,o-'A'});}
      static vector<U> m;int bi=-1; while(1){ m.assign(N,~0ULL);if(v.size()%64)m[N-1]=(1ULL<<(v.size()%64))-1; int cnt=0;
        for(auto[j,x]:z)for(int q=0;q<N;q++)m[q]&=bits[len][j][x][q]; for(U q:m)cnt+=__builtin_popcountll(q);
        if(cnt){int k=ri(cnt);for(int q=0;q<N;q++){int p=__builtin_popcountll(m[q]);if(k>=p){k-=p;continue;}U y=m[q];while(k--)y&=y-1;bi=q*64+__builtin_ctzll(y);break;}break;}
        z.erase(z.begin()+ri(z.size())); }
      for(int j=0;j<len;j++)at(s+j)=v[bi][j]; if(s>0)at(s-1)=0; if(s+len<n1)at(s+len)=0; lo=s-1;hi=s+len; }
    double ne=e+teil(row,i,lo,hi); double u=-T*log(1-rnd()),nx=0; bool ok=f<=0.25?ne<=e+u:ne<=e+ex+u; if(ok&&f>0.25){nx=extra();ok=ne+nx<=e+ex+u;} if(ok){e=ne;ex=nx;if(f>0.4&&ex==0&&e<best-1e-9&&valid()){best=e;memcpy(bg,g,sizeof g);}} else {memcpy(g,old,sizeof g);memcpy(le,ole,sizeof le);memcpy(ce,oce,sizeof ce);} }
  flicken();merken();if(best>1e8)return 1; cerr<<best<<" it="<<it<<"\n";
  for(int r=0;r<H;r++){for(int c=0;c<W;c++)putchar(bg[r][c]?bg[r][c]:'.');puts("");} }
