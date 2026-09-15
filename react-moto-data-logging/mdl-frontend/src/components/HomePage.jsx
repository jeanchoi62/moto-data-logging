import React, {useEffect, useState} from 'react'
import Button from 'react-bootstrap/Button';


const HomePageComponent = () =>  {

    const handleClck = () => {
      alert('Button was clicked');
    };

    return (
        <section className='p-5'>
          <h1 className=' text-center'>MOTORCYCLE TRACK DAY HISTORY</h1>
        </section>
        


    )
}

export default HomePageComponent;